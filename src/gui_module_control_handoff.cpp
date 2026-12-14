#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/module_control_capabilities.hpp"
#include "slinkywinky/menu.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/menu_render.hpp"
#include <algorithm>
#include <limits>
#include <string_view>
#include <utility>

namespace slinkywinky {
namespace {
// One GUI acknowledgement is a transaction for exactly one requested
// module. A valid version/epoch and a matching target bit alone are not
// sufficient: an unrelated owner state, roster, or world-readiness change
// must be published independently before another GUI request is admitted.
bool single_request_delta(const ModuleArrayListSnapshot& before,
                          const ModuleArrayListSnapshot& after,
                          const GuiModuleControlRequest& request) {
    if(before.contract_version!=after.contract_version ||
       before.source_sequence!=request.observed_source_sequence ||
       before.world_generation!=request.world_generation ||
       before.world_generation!=after.world_generation ||
       before.world_ready!=after.world_ready ||
       before.modules.size()!=after.modules.size())return false;
    bool targeted=false;
    for(std::size_t i=0;i<before.modules.size();++i) {
        const auto& old=before.modules[i];
        const auto& now=after.modules[i];
        if(old.canonical_name!=now.canonical_name ||
           old.world_generation!=now.world_generation)return false;
        if(old.canonical_name==request.canonical_name) {
            if(targeted || old.requested_enabled==request.enable ||
               now.requested_enabled!=request.enable)return false;
            targeted=true;
        } else if(old.requested_enabled!=now.requested_enabled ||
                  old.active_in_world!=now.active_in_world)return false;
    }
    return targeted;
}
}
GuiModuleControlHandoff::GuiModuleControlHandoff()
    :gui_owner_(std::this_thread::get_id()) {}

bool GuiModuleControlHandoff::module_owner_locked() const noexcept {
    return module_owner_!=std::thread::id{} &&
        module_owner_==std::this_thread::get_id();
}
void GuiModuleControlHandoff::retire_locked() noexcept {
    view_.phase=GuiModuleControlPhase::Retired;
    view_.request.reset();
    view_.last_confirmed_active=false;
}
bool GuiModuleControlHandoff::queue_verified_toggle(
        std::string_view selected,
        const ModuleArrayListSnapshot& snapshot) {
    // The caller has already checked source validity and (for painted
    // requests) the entire immutable render receipt. Do NOT re-read the
    // independently published feed here: it can advance between checks,
    // creating a different pending request even after a failed gesture.
    const auto it=std::find_if(
        snapshot.modules.begin(),snapshot.modules.end(),
        [selected](const ModuleArrayListState& row){
            return std::string_view(row.canonical_name)==selected;
        });
    if(it==snapshot.modules.end())return false;
    std::lock_guard<std::mutex> guard(mutex_);
    if(view_.phase==GuiModuleControlPhase::Retired ||
       view_.phase==GuiModuleControlPhase::Pending ||
       view_.phase==GuiModuleControlPhase::Dispatched ||
       next_request_id_==0 ||
       next_request_id_==std::numeric_limits<std::uint64_t>::max() ||
       snapshot.source_sequence<view_.last_confirmed_source_sequence)
        return false;
    GuiModuleControlRequest request;
    request.id=next_request_id_;
    request.observed_source_sequence=snapshot.source_sequence;
    request.world_generation=snapshot.world_generation;
    request.canonical_name=std::string(selected);
    request.enable=!it->requested_enabled;
    view_.request=std::move(request);
    ++next_request_id_;
    view_.phase=GuiModuleControlPhase::Pending;
    return true;
}
bool GuiModuleControlHandoff::request_focused_toggle(
        const MenuState& menu,const MenuNavigation& navigation,
        const ModuleArrayListFeed& source,
        std::uint64_t expected_source_sequence) {
    // R264: all text, dropdown, profile, keybind and unload dialogs
    // own input exclusively. A held numeric drag also owns the pointer.
    // The old two-popup check could route a source toggle behind an
    // unrelated open modal.
    if(std::this_thread::get_id()!=gui_owner_ ||
       !navigation.owns_menu(menu) || menu.modal_input_owned() ||
       menu.numeric_drag_preview().has_value())
        return false;
    const auto focus=navigation.visible_focus();
    const auto& catalog=official_module_catalog();
    if(!focus || *focus>=catalog.size() ||
       catalog[*focus].tab!=menu.tab())return false;
    const std::string_view selected=catalog[*focus].name;
    // R263: capability is distinct from native registration and from
    // actual acknowledged gameplay activation. This does not widen the
    // four JNI-backed native and three OFFLINE-only policy request gates.
    // The pinned R246 wire snapshot remains three rows, not four.
    if(!module_control_request_supported(module_control_capability(selected)))
        return false;
    // A snapshot may be read off the module owner, but cannot be forged
    // from MenuState::preview_enabled or interpreted as an acknowledgement.
    const auto copy=source.latest();
    if(!copy || !make_module_arraylist_display(*copy) ||
       (expected_source_sequence &&
        copy->source_sequence!=expected_source_sequence))return false;
    return queue_verified_toggle(selected,*copy);
}
// R404: source-row and native-state identity for a GUI-owner verified
// click. Any unpainted, preview-only, stale, conflicting or retargeted
// request must fail before entering the owner handoff queue.
bool GuiModuleControlHandoff::request_painted_native_toggle(
        const MenuState& menu,const MenuNavigation& navigation,
        const ModuleArrayListFeed& source,
        const MenuRenderFrame& frame,const MenuHit& released,
        std::uint64_t expected_source_sequence) {
    if(std::this_thread::get_id()!=gui_owner_ ||
       !navigation.owns_menu(menu) ||
       expected_source_sequence==0 ||
       released.kind!=MenuHitKind::Toggle ||
       released.tab!=frame.tab || frame.tab!=menu.tab() ||
       frame.is_placeholder || frame.visible.size()>8u ||
       frame.native_owner_paint.empty() ||
       frame.native_owner_paint.size()>kNativeOwnerProbeNames.size() ||
       menu.modal_input_owned() || menu.numeric_drag_preview())
        return false;
    const auto& catalog=official_module_catalog();
    const auto focus=navigation.visible_focus();
    if(!focus || *focus!=released.catalog_index ||
       *focus>=catalog.size() ||
       catalog[*focus].tab!=frame.tab ||
       module_control_capability(catalog[*focus].name)!=
           ModuleControlCapability::NativeOwnerProbe)
        return false;
    const auto item=std::find_if(
        frame.visible.begin(),frame.visible.end(),
        [&released](const MenuItem& row){
            return row.catalog_index==released.catalog_index;
        });
    if(item==frame.visible.end() ||
       item->title!=catalog[*focus].name)return false;
    const auto current=source.latest();
    if(!current || current->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*current))return false;
    // R426: validate the ENTIRE painted owner epoch, not just the clicked
    // switch. A conflicting or duplicated other-module receipt must not
    // authorize a GUI gesture, even if the focused receipt is correct.
    // The bounded four-entry scan needs no allocations or extra locks.
    const MenuNativeOwnerPaint* receipt=nullptr;
    for(const auto& entry:frame.native_owner_paint) {
        if(entry.source_sequence!=expected_source_sequence ||
           entry.world_generation!=current->world_generation ||
           entry.catalog_index>=catalog.size() ||
           catalog[entry.catalog_index].tab!=frame.tab ||
           module_control_capability(catalog[entry.catalog_index].name)!=
               ModuleControlCapability::NativeOwnerProbe)
            return false;
        for(const auto& prior:frame.native_owner_paint) {
            if(&prior==&entry)break;
            if(prior.catalog_index==entry.catalog_index)return false;
        }
        const auto painted=std::find_if(
            frame.visible.begin(),frame.visible.end(),
            [&entry](const MenuItem& row) {
                return row.catalog_index==entry.catalog_index;
            });
        if(painted==frame.visible.end() ||
           painted->title!=catalog[entry.catalog_index].name)
            return false;
        const auto native=std::find_if(
            current->modules.begin(),current->modules.end(),
            [&entry,&catalog](const ModuleArrayListState& row) {
                return row.canonical_name==catalog[entry.catalog_index].name;
            });
        if(native==current->modules.end() ||
           native->world_generation!=entry.world_generation ||
           native->requested_enabled!=entry.requested_enabled)
            return false;
        if(entry.catalog_index==*focus)receipt=&entry;
    }
    if(!receipt)return false;
    // Queue ONLY the already checked source/paint epoch. There must not be
    // a second feed read between receipt validation and admission. If the
    // owner publishes another epoch concurrently, its dequeue-time current
    // feed validation refuses this pending request without retiring a
    // healthy newer publication.
    return queue_verified_toggle(catalog[*focus].name,*current);
}

std::optional<GuiModuleControlRequest>
GuiModuleControlHandoff::take_on_module_owner_if_current(
    const ModuleArrayListFeed& source) {
    // Read an immutable publication before taking the handoff lock.
    // The actual owner must also fence the game/world state at application.
    const auto current=source.latest();
    std::lock_guard<std::mutex> guard(mutex_);
    if(view_.phase!=GuiModuleControlPhase::Pending ||
       !view_.request)return std::nullopt;
    if(module_owner_!=std::thread::id{} && !module_owner_locked())
        return std::nullopt;
    const auto& request=*view_.request;
    // A valid but newer owner publication invalidates this gesture
    // WITHOUT quarantining the transport. Ordinary source advances can
    // race a GUI click; only a genuinely unhealthy/malformed owner feed
    // requires terminal retirement.
    const bool healthy=current.has_value() &&
        make_module_arraylist_display(*current).has_value();
    bool valid=healthy &&
        current->source_sequence==request.observed_source_sequence &&
        current->world_generation==request.world_generation;
    if(valid) {
        const auto it=std::find_if(
            current->modules.begin(),current->modules.end(),
            [&request](const ModuleArrayListState& row){
                return row.canonical_name==request.canonical_name;
            });
        valid=it!=current->modules.end() &&
              it->world_generation==request.world_generation &&
              it->requested_enabled!=request.enable;
    }
    if(!valid) {
        if(healthy &&
           current->source_sequence>request.observed_source_sequence) {
            // No native action was dispatched. Preserve the authoritative
            // feed and allow a fresh, newly authenticated GUI gesture
            // against its current source version. Old request IDs remain
            // unacknowledgeable because this is not Dispatched.
            view_.phase=GuiModuleControlPhase::Denied;
            view_.request.reset(); // superseded, never dispatched
        } else {
            // Missing/malformed owner source or an inconsistent same-version
            // state is not an ordinary superseded request.
            retire_locked();
        }
        return std::nullopt;
    }
    if(module_owner_==std::thread::id{})
        module_owner_=std::this_thread::get_id();
    view_.phase=GuiModuleControlPhase::Dispatched;
    return view_.request;
}

std::optional<GuiModuleControlRequest>
GuiModuleControlHandoff::take_on_module_owner() {
    std::lock_guard<std::mutex> guard(mutex_);
    if(view_.phase!=GuiModuleControlPhase::Pending ||
       !view_.request)return std::nullopt;
    if(module_owner_==std::thread::id{})
        module_owner_=std::this_thread::get_id();
    if(!module_owner_locked())return std::nullopt;
    view_.phase=GuiModuleControlPhase::Dispatched;
    return view_.request; // value-only, no GUI or game pointers
}
bool GuiModuleControlHandoff::acknowledge_on_module_owner(
        std::uint64_t id,const ModuleArrayListSnapshot& acknowledged,
        ModuleArrayListFeed& published_view) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!module_owner_locked() ||
       view_.phase!=GuiModuleControlPhase::Dispatched ||
       !view_.request || view_.request->id!=id)return false;
    const auto& request=*view_.request;
    // Compare the entire immutable owner baseline before conditional publish.
    // publish_if_current() subsequently checks that it is still the exact
    // baseline under the feed lock (no check-then-publish race).
    const auto prior=published_view.latest();
    const auto result=make_module_arraylist_display(acknowledged);
    const auto match=std::find_if(acknowledged.modules.begin(),
        acknowledged.modules.end(),[&request](const ModuleArrayListState& row){
            return row.canonical_name==request.canonical_name;
        });
    if(!result || !prior ||
       !single_request_delta(*prior,acknowledged,request) ||
       match==acknowledged.modules.end() ||
       acknowledged.source_sequence<=request.observed_source_sequence ||
       // An admitted GUI request belongs to exactly one world epoch.
       // Do not complete an old title/world request against a new world,
       // even if its module name and desired state happen to match.
       acknowledged.world_generation!=request.world_generation ||
       match->requested_enabled!=request.enable) {
        // Invalid or out-of-epoch acknowledgement retires only its
        // request. An independently healthy owner feed is not revoked.
        retire_locked();
        return false;
    }
    // A producer can publish a newer valid snapshot AFTER dequeue.
    // A checked publish against the exact consumed source version
    // prevents either a stale ACK or an invalid ACK from destroying
    // that independently owned state.
    if(!published_view.publish_if_current(
           acknowledged,request.observed_source_sequence,
           request.world_generation)) {
        retire_locked();
        return false;
    }
    view_.phase=GuiModuleControlPhase::Acknowledged;
    view_.last_confirmed_source_sequence=acknowledged.source_sequence;
    view_.last_confirmed_active=match->active_in_world;
    return true;
}
bool GuiModuleControlHandoff::deny_on_module_owner(std::uint64_t id) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!module_owner_locked() ||
       view_.phase!=GuiModuleControlPhase::Dispatched ||
       !view_.request || view_.request->id!=id)return false;
    view_.phase=GuiModuleControlPhase::Denied;
    // The authoritative state feed remains unchanged on a denial.
    return true;
}
GuiModuleControlView GuiModuleControlHandoff::view() const {
    std::lock_guard<std::mutex> guard(mutex_);
    return view_;
}
void GuiModuleControlHandoff::retire() {
    std::lock_guard<std::mutex> guard(mutex_);
    retire_locked();
}
} // namespace slinkywinky
