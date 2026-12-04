#pragma once
// R447: native Anti Debuff's recovered Effects/Blindness and
// Effects/Nausea widgets use one value-only publication and one immutable
// GUI-to-native request. No JNI, game-field writes or original hooks here.
#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <limits>
#include <mutex>
#include <optional>
#include <string_view>
#include <thread>

namespace slinkywinky {
struct AntiDebuffGuiSettingsState {
    std::uint64_t source_sequence=0,world_generation=0,revision=0;
    bool overridden=false,blindness=false,nausea=false;
};
enum class AntiDebuffGuiSetting : unsigned char { Blindness,Nausea };
inline std::optional<AntiDebuffGuiSetting>
anti_debuff_source_boolean(std::size_t widget_index) noexcept {
    const auto& widgets=recovered_widget_catalog();
    if(widget_index>=widgets.size())return std::nullopt;
    const auto& w=widgets[widget_index];
    if(std::string_view(w.module)!="Anti Debuff" ||
       std::string_view(w.group)!="Effects" ||
       w.kind!=RecoveredWidgetKind::Boolean)return std::nullopt;
    if(std::string_view(w.label)=="Blindness")
        return AntiDebuffGuiSetting::Blindness;
    if(std::string_view(w.label)=="Nausea")
        return AntiDebuffGuiSetting::Nausea;
    return std::nullopt;
}
inline bool anti_debuff_source_row(
        const ModuleArrayListSnapshot& source) noexcept {
    if(!make_module_arraylist_display(source))return false;
    unsigned matches=0;
    for(const auto& row:source.modules) {
        if(row.canonical_name!="Anti Debuff")continue;
        if(row.world_generation!=source.world_generation)return false;
        ++matches;
    }
    return matches==1u;
}
class AntiDebuffGuiSettingsFeed final {
public:
    AntiDebuffGuiSettingsFeed():owner_(std::this_thread::get_id()) {}
    AntiDebuffGuiSettingsFeed(const AntiDebuffGuiSettingsFeed&)=delete;
    AntiDebuffGuiSettingsFeed& operator=(const AntiDebuffGuiSettingsFeed&)=delete;
    template<class NativeOwner>
    bool publish_on_owner(const NativeOwner& native,
            const ModuleArrayListFeed& source,std::uint64_t revision) {
        if(std::this_thread::get_id()!=owner_ || revision==0)return false;
        const auto published=source.latest();
        const auto settings=native.anti_debuff_settings();
        const auto module=native.control_state("Anti Debuff");
        if(!published || !anti_debuff_source_row(*published) ||
           !settings || !module ||
           module->world_generation!=published->world_generation ||
           settings->world_generation!=published->world_generation ||
           native.generation()!=published->world_generation)return false;
        // A settings receipt is admissible only when the SAME native
        // owner independently reports the selected/active module bits.
        // Never paint a coherent-looking but foreign module feed.
        bool matched=false;
        for(const auto& row:published->modules) {
            if(row.canonical_name!="Anti Debuff")continue;
            if(row.requested_enabled!=module->requested_enabled ||
               row.active_in_world!=module->active_in_world)
                return false;
            matched=true;
        }
        if(!matched)return false;
        std::lock_guard<std::mutex> guard(mutex_);
        if(retired_ || revision<=last_revision_ ||
           (state_ && (published->world_generation<state_->world_generation ||
                       published->source_sequence<state_->source_sequence)))
            return false;
        state_=AntiDebuffGuiSettingsState{
            published->source_sequence,published->world_generation,
            revision,settings->overridden,settings->blindness,settings->nausea};
        last_revision_=revision;
        return true;
    }
    std::optional<AntiDebuffGuiSettingsState> latest() const {
        std::lock_guard<std::mutex> guard(mutex_);
        return retired_?std::nullopt:state_;
    }
    bool retire_on_owner() {
        if(std::this_thread::get_id()!=owner_)return false;
        std::lock_guard<std::mutex> guard(mutex_);
        retired_=true;state_.reset();return true;
    }
private:
    const std::thread::id owner_;
    mutable std::mutex mutex_;
    std::optional<AntiDebuffGuiSettingsState> state_;
    std::uint64_t last_revision_=0;
    bool retired_=false;
};
struct GuiAntiDebuffSettingsRequest {
    std::uint64_t id=0,source_sequence=0,world_generation=0,revision=0;
    AntiDebuffGuiSetting setting=AntiDebuffGuiSetting::Blindness;
    bool desired=false;
    // R448: a one-option edit must not silently change its sibling.
    bool prior_blindness=false;
    bool prior_nausea=false;
};
class GuiAntiDebuffSettingsHandoff final {
public:
    GuiAntiDebuffSettingsHandoff():gui_owner_(std::this_thread::get_id()) {}
    GuiAntiDebuffSettingsHandoff(const GuiAntiDebuffSettingsHandoff&)=delete;
    GuiAntiDebuffSettingsHandoff&
        operator=(const GuiAntiDebuffSettingsHandoff&)=delete;
    // The released hit must originate from the exact externally admitted
    // and actually painted source-owner frame; no preview-only checkbox is
    // allowed to constitute a settings ACK.
    bool request_painted_boolean_toggle(
            const MenuState& menu,const MenuNavigation& navigation,
            const MenuRenderFrame& painted,const MenuHit& released,
            const ModuleArrayListFeed& source,
            const AntiDebuffGuiSettingsFeed& settings,
            std::uint64_t expected_source_sequence) {
        if(std::this_thread::get_id()!=gui_owner_ ||
           !navigation.owns_menu(menu) ||
           menu.modal_input_owned() || menu.numeric_drag_preview() ||
           expected_source_sequence==0 || painted.epoch==0 ||
           painted.sequence==0 || painted.is_placeholder ||
           painted.tab!=MenuTab::Visual ||
           menu.tab()!=MenuTab::Visual ||
           released.kind!=MenuHitKind::RecoveredBooleanPreview ||
           released.tab!=painted.tab ||
           released.catalog_index>=official_module_catalog().size() ||
           std::string_view(official_module_catalog()[
               released.catalog_index].name)!="Anti Debuff" ||
           !menu.expanded(released.catalog_index))
            return false;
        const auto setting=anti_debuff_source_boolean(released.control_index);
        const auto current=source.latest();
        const auto flags=settings.latest();
        if(!setting || !current || !flags ||
           !flags->overridden ||
           flags->source_sequence!=expected_source_sequence ||
           current->source_sequence!=expected_source_sequence ||
           flags->world_generation!=current->world_generation ||
           !anti_debuff_source_row(*current) ||
           !painted.native_anti_debuff_settings_paint)
            return false;
        const auto& paintedSettings=*painted.native_anti_debuff_settings_paint;
        // R452: source-IDENTICAL read-only Forge/WGL copies are NOT
        // native owner receipts, irrespective of matching data/geometry.
        if(paintedSettings.origin!=MenuAntiDebuffPaintOrigin::NativeOwner ||
           paintedSettings.source_sequence!=flags->source_sequence ||
           paintedSettings.world_generation!=flags->world_generation ||
           paintedSettings.settings_revision!=flags->revision ||
           paintedSettings.blindness!=flags->blindness ||
           paintedSettings.nausea!=flags->nausea)
            return false;
        bool painted_module=false;
        for(const auto& row:painted.visible) {
            if(row.catalog_index==released.catalog_index &&
               row.title=="Anti Debuff")painted_module=true;
        }
        bool painted_owner=false;
        for(const auto& row:painted.native_owner_paint) {
            if(row.catalog_index==released.catalog_index &&
               row.source_sequence==expected_source_sequence &&
               row.world_generation==flags->world_generation)
                painted_owner=true;
        }
        if(!painted_module || !painted_owner)return false;
        const auto& catalog=recovered_widget_catalog();
        std::array<const RecoveredWidget*,5> visible{};
        if(!recovered_widget_visible_page("Anti Debuff",
            menu.settings_offset(released.catalog_index),
            static_cast<int>(menu.aim_preview_mode()),
            static_cast<int>(menu.target_preview_mode()),visible))
            return false;
        if(std::find(visible.begin(),visible.end(),
                    &catalog[released.control_index])==visible.end())
            return false;
        const bool current_value=*setting==AntiDebuffGuiSetting::Blindness?
            flags->blindness:flags->nausea;
        if(painted.recovered_boolean_overrides[released.control_index]!=
           std::optional<bool>(current_value))return false;
        std::lock_guard<std::mutex> guard(mutex_);
        // One retained GUI handoff serves successive independently
        // acknowledged settings clicks. Pending/Dispatched requests and
        // retired sessions must never be overwritten by a newer gesture.
        if(phase_==GuiModuleControlPhase::Retired ||
           phase_==GuiModuleControlPhase::Pending ||
           phase_==GuiModuleControlPhase::Dispatched ||
           next_id_==std::numeric_limits<std::uint64_t>::max())return false;
        pending_=GuiAntiDebuffSettingsRequest{
            next_id_++,flags->source_sequence,flags->world_generation,
            flags->revision,*setting,!current_value,
            flags->blindness,flags->nausea};
        phase_=GuiModuleControlPhase::Pending;
        return true;
    }
    std::optional<GuiAntiDebuffSettingsRequest> take_on_owner_if_current(
            const ModuleArrayListFeed& source,
            const AntiDebuffGuiSettingsFeed& settings) {
        const auto current=source.latest();
        const auto flags=settings.latest();
        std::lock_guard<std::mutex> guard(mutex_);
        if(phase_!=GuiModuleControlPhase::Pending || !pending_)return std::nullopt;
        if(module_owner_!=std::thread::id{} &&
           module_owner_!=std::this_thread::get_id())return std::nullopt;
        if(!current || !flags || !anti_debuff_source_row(*current) ||
           !flags->overridden ||
           flags->source_sequence!=pending_->source_sequence ||
           current->source_sequence!=pending_->source_sequence ||
           flags->world_generation!=pending_->world_generation ||
           current->world_generation!=pending_->world_generation ||
           flags->revision!=pending_->revision ||
           flags->blindness!=pending_->prior_blindness ||
           flags->nausea!=pending_->prior_nausea) {
            phase_=GuiModuleControlPhase::Retired;pending_.reset();
            return std::nullopt;
        }
        module_owner_=std::this_thread::get_id();
        phase_=GuiModuleControlPhase::Dispatched;
        return pending_;
    }
    bool acknowledge_on_owner(std::uint64_t request_id,
            const ModuleArrayListFeed& source,
            const AntiDebuffGuiSettingsFeed& settings) {
        const auto now=source.latest();
        const auto flags=settings.latest();
        std::lock_guard<std::mutex> guard(mutex_);
        // Foreign acknowledgement cannot retire an otherwise valid GUI
        // session; it has no authority to alter the owner-owned phase.
        if(module_owner_!=std::this_thread::get_id())return false;
        if(phase_!=GuiModuleControlPhase::Dispatched || !pending_ ||
           pending_->id!=request_id || !now || !flags ||
           !anti_debuff_source_row(*now) ||
           now->source_sequence!=pending_->source_sequence ||
           flags->source_sequence!=pending_->source_sequence ||
           now->world_generation!=pending_->world_generation ||
           flags->world_generation!=pending_->world_generation ||
           !flags->overridden ||
           pending_->revision==std::numeric_limits<std::uint64_t>::max() ||
           flags->revision!=pending_->revision+1u ||
           flags->blindness!=(pending_->setting==
               AntiDebuffGuiSetting::Blindness?
               pending_->desired:pending_->prior_blindness) ||
           flags->nausea!=(pending_->setting==
               AntiDebuffGuiSetting::Nausea?
               pending_->desired:pending_->prior_nausea)) {
            phase_=GuiModuleControlPhase::Retired;pending_.reset();
            return false;
        }
        phase_=GuiModuleControlPhase::Acknowledged;pending_.reset();
        return true;
    }
    GuiModuleControlPhase phase() const {
        std::lock_guard<std::mutex> guard(mutex_);return phase_;
    }
    void retire() {
        std::lock_guard<std::mutex> guard(mutex_);
        phase_=GuiModuleControlPhase::Retired;pending_.reset();
    }
private:
    const std::thread::id gui_owner_;
    std::thread::id module_owner_{};
    mutable std::mutex mutex_;
    GuiModuleControlPhase phase_=GuiModuleControlPhase::Idle;
    std::optional<GuiAntiDebuffSettingsRequest> pending_;
    std::uint64_t next_id_=1;
};
// Native-owner application, not a GUI callback. Nothing is written to
// Minecraft; accepted configuration is used by the separately attested
// native event18 policy layer.
template<class NativeOwner>
bool apply_gui_anti_debuff_settings_on_owner(
        NativeOwner& native,GuiAntiDebuffSettingsHandoff& handoff,
        const ModuleArrayListFeed& source,AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t response_revision) {
    const auto request=handoff.take_on_owner_if_current(source,settings);
    if(!request)return false;
    const auto before=native.anti_debuff_settings();
    const auto module=native.control_state("Anti Debuff");
    const auto old=settings.latest();
    const auto published=source.latest();
    if(!before || !module || !old || !published ||
       !anti_debuff_source_row(*published) || !before->overridden ||
       native.generation()!=request->world_generation ||
       module->world_generation!=request->world_generation ||
       before->world_generation!=request->world_generation ||
       published->source_sequence!=request->source_sequence ||
       published->world_generation!=request->world_generation ||
       old->revision!=request->revision ||
       before->blindness!=old->blindness ||
       before->nausea!=old->nausea ||
       request->revision==std::numeric_limits<std::uint64_t>::max() ||
       response_revision!=request->revision+1u) {
        handoff.retire();return false;
    }
    const auto row=std::find_if(
        published->modules.begin(),published->modules.end(),
        [](const ModuleArrayListState& entry) {
            return entry.canonical_name=="Anti Debuff";
        });
    if(row==published->modules.end() ||
       row->requested_enabled!=module->requested_enabled ||
       row->active_in_world!=module->active_in_world) {
        handoff.retire();return false;
    }
    const bool blindness=request->setting==AntiDebuffGuiSetting::Blindness?
        request->desired:before->blindness;
    const bool nausea=request->setting==AntiDebuffGuiSetting::Nausea?
        request->desired:before->nausea;
    if(!native.configure_anti_debuff(blindness,nausea)) {
        handoff.retire();return false;
    }
    const auto after=native.anti_debuff_settings();
    if(!after || !after->overridden ||
       after->world_generation!=request->world_generation ||
       after->blindness!=blindness || after->nausea!=nausea ||
       !settings.publish_on_owner(native,source,response_revision) ||
       !handoff.acknowledge_on_owner(request->id,source,settings)) {
        // A mutated but unacknowledged native owner MUST NOT retain a
        // stale settings publication as though the GUI action succeeded.
        settings.retire_on_owner();handoff.retire();return false;
    }
    return true;
}
inline bool apply_anti_debuff_settings_paint_receipt(
        MenuRenderFrame& frame,const ModuleArrayListFeed& modules,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence) {
    const auto source=modules.latest();
    const auto flags=settings.latest();
    if(frame.is_placeholder || frame.tab!=MenuTab::Visual ||
       !source || !flags || !flags->overridden ||
       flags->source_sequence!=expected_source_sequence ||
       source->source_sequence!=expected_source_sequence ||
       flags->world_generation!=source->world_generation ||
       !anti_debuff_source_row(*source))return false;
    const auto& catalog=official_module_catalog();
    std::optional<std::size_t> module;
    for(const auto& row:frame.visible) {
        if(row.title!="Anti Debuff")continue;
        if(module || row.catalog_index>=catalog.size() ||
           std::string_view(catalog[row.catalog_index].name)!="Anti Debuff" ||
           catalog[row.catalog_index].tab!=frame.tab)return false;
        module=row.catalog_index;
    }
    if(!module)return false;
    bool owner_painted=false;
    for(const auto& row:frame.native_owner_paint) {
        if(row.catalog_index==*module &&
           row.world_generation==flags->world_generation &&
           row.source_sequence==expected_source_sequence)
            owner_painted=true;
    }
    if(!owner_painted ||
       frame.native_anti_debuff_settings_paint)
        return false;
    // R448: carry an immutable source-settings receipt on the precise WGL
    // frame. The physical release handler must inspect this receipt BEFORE
    // it can choose between native and local-preview dispatch.
    frame.native_anti_debuff_settings_paint=
        MenuNativeAntiDebuffSettingsPaint{
            flags->source_sequence,flags->world_generation,flags->revision,
            flags->blindness,flags->nausea,
            MenuAntiDebuffPaintOrigin::NativeOwner};
    const auto& widgets=recovered_widget_catalog();
    unsigned bound=0;
    for(std::size_t i=0;i<widgets.size();++i) {
        const auto s=anti_debuff_source_boolean(i);
        if(!s)continue;
        frame.recovered_boolean_overrides[i]=
            *s==AntiDebuffGuiSetting::Blindness?
            flags->blindness:flags->nausea;
        ++bound;
    }
    return bound==2u;
}
} // namespace slinkywinky
