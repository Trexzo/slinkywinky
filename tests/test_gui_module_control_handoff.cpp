#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/module_control_capabilities.hpp"
#include "slinkywinky/menu.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_profile.hpp"
#include <iostream>
#include <stdexcept>
#include <thread>
using namespace slinkywinky;
#define CHECK(x) do {if(!(x))throw std::runtime_error("R210 " #x);}while(false)

static bool admit_on_worker(GuiModuleControlHandoff& handoff,
    ModuleArrayListFeed& feed,const ModuleArrayListSnapshot& ack,
    bool should_accept) {
    bool result=false;
    std::thread module([&] {
        const auto request=handoff.take_on_module_owner_if_current(feed);
        if(!request)return;
        result=should_accept ?
            handoff.acknowledge_on_module_owner(request->id,ack,feed) :
            handoff.deny_on_module_owner(request->id);
    });
    module.join();
    return result;
}

static void r245_three_module_request_fixture(const char* name,
        std::size_t row,std::size_t catalog_index,bool world_ready) {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Move));
    for(std::size_t i=0;i<row;i++)CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==catalog_index);
    ModuleArrayListSnapshot source;
    source.source_sequence=31u;
    source.world_generation=4u;
    source.world_ready=world_ready;
    source.modules={{name,false,false,4u}};
    ModuleArrayListFeed feed;
    CHECK(feed.publish(source));
    GuiModuleControlHandoff enable;
    CHECK(enable.request_focused_toggle(menu,nav,feed,31u));
    CHECK(enable.view().request &&
          enable.view().request->canonical_name==name &&
          enable.view().request->enable);
    CHECK(menu.toggle_preview(catalog_index));
    CHECK(menu.preview_enabled(catalog_index));
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    source.source_sequence=32u;
    source.modules[0].requested_enabled=true;
    source.modules[0].active_in_world=world_ready;
    CHECK(admit_on_worker(enable,feed,source,true));
    CHECK(enable.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(enable.view().last_confirmed_active==world_ready);
    const auto display=make_module_arraylist_display(*feed.latest());
    CHECK(display && display->active_names.size()==(world_ready?1u:0u));
    if(world_ready)CHECK(display->active_names[0]==name);
    CHECK(menu.preview_enabled(catalog_index));
    GuiModuleControlHandoff disable;
    CHECK(disable.request_focused_toggle(menu,nav,feed,32u));
    CHECK(disable.view().request &&
          disable.view().request->canonical_name==name &&
          !disable.view().request->enable);
    source.source_sequence=33u;
    source.modules[0].requested_enabled=false;
    source.modules[0].active_in_world=false;
    CHECK(admit_on_worker(disable,feed,source,true));
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    CHECK(menu.preview_enabled(catalog_index)); // preview stays inert
}


static void r397_anti_debuff_native_gui_request_fixture() {
    // Real recovered Visual-tab focus / GUI handoff, not a fabricated
    // presentation flag. Minecraft field writes are not part of this test.
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Visual));
    const auto& original=official_module_catalog();
    std::size_t visualIndex=original.size();
    for(std::size_t i=0;i<original.size();++i)
        if(std::string_view(original[i].name)=="Anti Debuff") {
            visualIndex=i;
            CHECK(original[i].tab==MenuTab::Visual);
            break;
        }
    CHECK(visualIndex<original.size());
    for(std::size_t steps=0;steps<original.size() &&
        (!nav.visible_focus() || *nav.visible_focus()!=visualIndex);++steps)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==visualIndex);
    CHECK(module_control_capability("Anti Debuff")==
          ModuleControlCapability::NativeOwnerProbe);
    ModuleArrayListSnapshot source;
    source.source_sequence=370u;
    source.world_generation=37u;
    source.world_ready=true;
    source.modules={{"Anti Debuff",false,false,37u}};
    ModuleArrayListFeed feed;
    CHECK(feed.publish(source));

    GuiModuleControlHandoff enable;
    CHECK(enable.request_focused_toggle(menu,nav,feed,370u));
    CHECK(enable.view().request &&
          enable.view().request->canonical_name=="Anti Debuff" &&
          enable.view().request->enable &&
          enable.view().request->observed_source_sequence==370u);
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    // GUI thread alone cannot fabricate the owner acknowledgement.
    CHECK(!enable.acknowledge_on_module_owner(
        enable.view().request->id,source,feed));
    source.source_sequence=371u;
    source.modules[0].requested_enabled=true;
    source.modules[0].active_in_world=true;
    CHECK(admit_on_worker(enable,feed,source,true));
    const auto display=make_module_arraylist_display(*feed.latest());
    CHECK(display && display->active_names.size()==1u &&
          display->active_names.front()=="Anti Debuff");
    CHECK(enable.view().phase==GuiModuleControlPhase::Acknowledged);

    GuiModuleControlHandoff disable;
    CHECK(disable.request_focused_toggle(menu,nav,feed,371u));
    CHECK(disable.view().request &&
          disable.view().request->canonical_name=="Anti Debuff" &&
          !disable.view().request->enable);
    source.source_sequence=372u;
    source.modules[0].requested_enabled=false;
    source.modules[0].active_in_world=false;
    CHECK(admit_on_worker(disable,feed,source,true));
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    CHECK(disable.view().phase==GuiModuleControlPhase::Acknowledged);
}

// R427: a GUI request admitted on the title screen must NOT be
// acknowledged in a subsequently created singleplayer world. The owner
// must re-admit a fresh request in the new generation.
static void r427_world_transition_fixture() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Move));
    for(unsigned i=0;i<8u;++i)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==25u);

    ModuleArrayListSnapshot title;
    title.source_sequence=50u;
    title.world_generation=0u;
    title.world_ready=false;
    title.modules={{"Sprint",false,false,0u}};
    ModuleArrayListFeed feed;
    CHECK(feed.publish(title));
    GuiModuleControlHandoff oldRequest;
    CHECK(oldRequest.request_focused_toggle(menu,nav,feed,50u));
    CHECK(oldRequest.view().request &&
          oldRequest.view().request->world_generation==0u);
    auto newWorld=title;
    newWorld.source_sequence=51u;
    newWorld.world_generation=1u;
    newWorld.world_ready=true;
    newWorld.modules[0].world_generation=1u;
    newWorld.modules[0].requested_enabled=true;
    newWorld.modules[0].active_in_world=true;
    CHECK(make_module_arraylist_display(newWorld));
    CHECK(!admit_on_worker(oldRequest,feed,newWorld,true));
    CHECK(oldRequest.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==50u &&
          feed.latest()->world_generation==0u);

    // A genuine same-generation, later owner acknowledgement remains
    // valid even when the world is absent (requested != active).
    ModuleArrayListFeed fresh;
    auto sameWorld=title;
    sameWorld.source_sequence=60u;
    CHECK(fresh.publish(sameWorld));
    GuiModuleControlHandoff allowed;
    CHECK(allowed.request_focused_toggle(menu,nav,fresh,60u));
    sameWorld.source_sequence=61u;
    sameWorld.modules[0].requested_enabled=true;
    CHECK(admit_on_worker(allowed,fresh,sameWorld,true));
    CHECK(allowed.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(!allowed.view().last_confirmed_active);
    CHECK(fresh.latest() && fresh.latest()->world_generation==0u);
    std::cout<<"R427_GUI_REQUEST_WORLD_GENERATION_FENCE_PASS\n";
}

// R430: stale queued UI work must be fenced BEFORE the module owner
// applies any effect; a healthy newer owner feed must not be retired.
static void r430_predequeue_world_fence_fixture() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Move));
    for(unsigned i=0;i<8u;++i)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==25u);
    auto initial=ModuleArrayListSnapshot{};
    initial.source_sequence=100u;
    initial.world_generation=7u;
    initial.world_ready=true;
    initial.modules={{"Sprint",false,false,7u}};
    ModuleArrayListFeed feed;
    CHECK(feed.publish(initial));
    GuiModuleControlHandoff handoff;
    CHECK(handoff.request_focused_toggle(menu,nav,feed,100u));

    auto worldChange=initial;
    worldChange.source_sequence=101u;
    worldChange.world_generation=8u;
    worldChange.modules[0].world_generation=8u;
    CHECK(feed.publish(worldChange));
    bool accepted=true;
    std::thread owner([&] {
        accepted=handoff.take_on_module_owner_if_current(feed).has_value();
    });
    owner.join();
    CHECK(!accepted && handoff.view().phase==GuiModuleControlPhase::Denied);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->world_generation==8u);
    // The SAME handoff remains usable after a superseded world request;
    // a fresh GUI edge consumes a new request ID from the newer source.
    CHECK(handoff.request_focused_toggle(menu,nav,feed,101u));
    CHECK(handoff.view().request && handoff.view().request->id==2u);

    // Even when the world stays the same, any intervening authoritative
    // publication makes an unconsumed request stale, not terminal.
    worldChange.source_sequence=102u;
    CHECK(feed.publish(worldChange));
    accepted=true;
    std::thread owner2([&] {
        accepted=handoff.take_on_module_owner_if_current(feed).has_value();
    });
    owner2.join();
    CHECK(!accepted &&
          handoff.view().phase==GuiModuleControlPhase::Denied);
    CHECK(!feed.retired() && feed.latest()->source_sequence==102u);

    // A third, new source-bound gesture can still execute and acknowledge
    // exactly one target through this SAME handoff, with no stale replay.
    CHECK(handoff.request_focused_toggle(menu,nav,feed,102u));
    CHECK(handoff.view().request && handoff.view().request->id==3u);
    auto ack=worldChange;
    ack.source_sequence=103u;
    ack.modules[0].requested_enabled=true;
    ack.modules[0].active_in_world=true;
    CHECK(admit_on_worker(handoff,feed,ack,true));
    CHECK(handoff.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(handoff.view().last_confirmed_source_sequence==103u);
    CHECK(feed.latest() && feed.latest()->source_sequence==103u);
    std::cout<<"R430_PREDEQUEUE_SOURCE_WORLD_FENCE_PASS\n";
}

// A separately published state can advance AFTER the owner dequeues a
// request but BEFORE its response. Rejecting that ACK must not destroy
// the healthy newer source, even if the request bit happens to agree.
static void post_dequeue_ack_owner_transaction_fixture() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Move));
    for(unsigned i=0;i<8u;++i)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==25u);

    ModuleArrayListSnapshot initial;
    initial.source_sequence=800u;
    initial.world_generation=80u;
    initial.world_ready=true;
    initial.modules={{"Sprint",false,false,80u}};
    ModuleArrayListFeed feed;
    CHECK(feed.publish(initial));
    GuiModuleControlHandoff staleWorld;
    CHECK(staleWorld.request_focused_toggle(menu,nav,feed,800u));
    bool dequeued=false,advanced=false,acknowledged=true;
    std::thread module([&] {
        const auto request=staleWorld.take_on_module_owner_if_current(feed);
        if(!request)return;
        dequeued=true;
        auto advancedWorld=initial;
        advancedWorld.source_sequence=801u;
        advancedWorld.world_generation=81u;
        advancedWorld.modules[0].world_generation=81u;
        advanced=feed.publish(advancedWorld);
        auto oldWorldAck=initial;
        oldWorldAck.source_sequence=802u;
        oldWorldAck.modules[0].requested_enabled=true;
        oldWorldAck.modules[0].active_in_world=true;
        acknowledged=staleWorld.acknowledge_on_module_owner(
            request->id,oldWorldAck,feed);
    });
    module.join();
    CHECK(dequeued && advanced && !acknowledged);
    CHECK(staleWorld.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==801u &&
          feed.latest()->world_generation==81u);
    CHECK(!staleWorld.request_focused_toggle(menu,nav,feed));

    // Same-generation advancement also closes the version window, even
    // if the eventual ACK has a newer sequence and the requested bit.
    GuiModuleControlHandoff sameWorld;
    CHECK(sameWorld.request_focused_toggle(menu,nav,feed,801u));
    dequeued=false;advanced=false;acknowledged=true;
    std::thread module2([&] {
        const auto request=sameWorld.take_on_module_owner_if_current(feed);
        if(!request)return;
        dequeued=true;
        auto parallel=initial;
        parallel.source_sequence=802u;
        parallel.world_generation=81u;
        parallel.modules[0].world_generation=81u;
        advanced=feed.publish(parallel);
        auto lateAck=parallel;
        lateAck.source_sequence=803u;
        lateAck.modules[0].requested_enabled=true;
        lateAck.modules[0].active_in_world=true;
        acknowledged=sameWorld.acknowledge_on_module_owner(
            request->id,lateAck,feed);
    });
    module2.join();
    CHECK(dequeued && advanced && !acknowledged);
    CHECK(sameWorld.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==802u);

    // Reject malformed owner answers without retiring the source, then
    // accept a clean same-world transaction through a FRESH handoff.
    GuiModuleControlHandoff malformed;
    CHECK(malformed.request_focused_toggle(menu,nav,feed,802u));
    auto bad=initial;
    bad.source_sequence=803u;
    bad.world_generation=81u;
    bad.modules[0].world_generation=81u;
    bad.modules[0].requested_enabled=true;
    bad.modules[0].active_in_world=true;
    bad.contract_version=2u;
    CHECK(!admit_on_worker(malformed,feed,bad,true));
    CHECK(malformed.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==802u);
    GuiModuleControlHandoff valid;
    CHECK(valid.request_focused_toggle(menu,nav,feed,802u));
    bad.contract_version=1u;
    CHECK(admit_on_worker(valid,feed,bad,true));
    CHECK(valid.view().phase==GuiModuleControlPhase::Acknowledged &&
          valid.view().last_confirmed_source_sequence==803u &&
          valid.view().last_confirmed_active);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==803u);
    std::cout<<"R430_POSTDEQUEUE_ACK_VERSION_CAS_PASS\n";
}

// A GUI ACK must never smuggle unrelated module state or roster changes.
// Both native-only and combined owner adapters reach this shared fence.
static void single_request_owner_delta_fixture() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Move));
    for(unsigned i=0;i<8u;++i)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==25u);

    ModuleArrayListSnapshot before;
    before.source_sequence=920u;
    before.world_generation=92u;
    before.world_ready=true;
    before.modules={
        {"No Jump Delay",true,true,92u},
        {"Sprint",false,false,92u},
        {"No Slow",false,false,92u}
    };
    ModuleArrayListFeed feed;
    CHECK(feed.publish(before));
    auto good=before;
    good.source_sequence=921u;
    good.modules[1].requested_enabled=true;
    good.modules[1].active_in_world=true;
    CHECK(make_module_arraylist_display(good));

    const auto rejected=[&](const ModuleArrayListSnapshot& invalid) {
        GuiModuleControlHandoff handoff;
        CHECK(handoff.request_focused_toggle(menu,nav,feed,920u));
        CHECK(!admit_on_worker(handoff,feed,invalid,true));
        CHECK(handoff.view().phase==GuiModuleControlPhase::Retired);
        const auto preserved=feed.latest();
        CHECK(!feed.retired() && preserved &&
              preserved->source_sequence==920u &&
              preserved->modules.size()==3u &&
              preserved->modules[0].requested_enabled &&
              !preserved->modules[1].requested_enabled &&
              !preserved->modules[2].requested_enabled);
    };
    auto changedOther=good;
    changedOther.modules[2].requested_enabled=true;
    changedOther.modules[2].active_in_world=true;
    CHECK(make_module_arraylist_display(changedOther));
    rejected(changedOther);

    changedOther=good;
    changedOther.modules[0].requested_enabled=false;
    changedOther.modules[0].active_in_world=false;
    CHECK(make_module_arraylist_display(changedOther));
    rejected(changedOther);

    changedOther=good;
    std::swap(changedOther.modules[0],changedOther.modules[2]);
    CHECK(make_module_arraylist_display(changedOther));
    rejected(changedOther);

    changedOther=good;
    changedOther.modules.pop_back();
    CHECK(make_module_arraylist_display(changedOther));
    rejected(changedOther);

    changedOther=good;
    changedOther.world_ready=false;
    changedOther.modules[0].active_in_world=false;
    changedOther.modules[1].active_in_world=false;
    CHECK(make_module_arraylist_display(changedOther));
    rejected(changedOther);

    GuiModuleControlHandoff accepted;
    CHECK(accepted.request_focused_toggle(menu,nav,feed,920u));
    CHECK(admit_on_worker(accepted,feed,good,true));
    CHECK(accepted.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(feed.latest() && feed.latest()->source_sequence==921u);
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.size()==2u);
    std::cout<<"GUI_ACK_SINGLE_REQUEST_DELTA_PASS\n";
}

int main() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation navigation(menu,profile);
    ModuleArrayListFeed feed;
    ModuleArrayListSnapshot source;
    source.source_sequence=10u;
    source.world_generation=9u;
    source.world_ready=true;
    source.modules={{"Sprint",false,false,9u}};
    CHECK(feed.publish(source));

    GuiModuleControlHandoff first;
    CHECK(!first.request_focused_toggle(menu,navigation,feed));
    CHECK(navigation.select_tab(MenuTab::Move));
    // Source catalog: Sprint is the ninth Move row (catalog index 25).
    for(int i=0;i<8;i++)CHECK(navigation.apply(MenuNavAction::NextRow));
    CHECK(navigation.visible_focus() && *navigation.visible_focus()==25u);
    MenuState unrelated;
    CHECK(unrelated.select(MenuTab::Move));
    CHECK(!first.request_focused_toggle(unrelated,navigation,feed));
    CHECK(menu.toggle_preview(25u)); // inert GUI preview, not an ack
    CHECK(menu.preview_enabled(25u));
    CHECK(!first.request_focused_toggle(menu,navigation,feed,999u));
    // R264: a real source keybind capture owns both keyboard and
    // background menu; no hidden module request may bypass it.
    CHECK(menu.begin_bind_capture(25u));
    CHECK(menu.modal_input_owned());
    CHECK(!first.request_focused_toggle(menu,navigation,feed,10u));
    CHECK(first.view().phase==GuiModuleControlPhase::Idle);
    CHECK(menu.cancel_bind_capture());
    CHECK(!menu.modal_input_owned());
    CHECK(first.request_focused_toggle(menu,navigation,feed,10u));
    CHECK(!first.request_focused_toggle(menu,navigation,feed));
    const auto pending=first.view();
    CHECK(pending.phase==GuiModuleControlPhase::Pending &&
        pending.request && pending.request->canonical_name=="Sprint" &&
        pending.request->enable && pending.request->observed_source_sequence==10u);
    CHECK(!make_module_arraylist_display(*feed.latest())->active_names.size());
    source.source_sequence=11u;
    source.modules[0].requested_enabled=true;
    source.modules[0].active_in_world=true;
    CHECK(admit_on_worker(first,feed,source,true));
    CHECK(first.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(first.view().last_confirmed_active);
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.size()==1u);
    CHECK(menu.preview_enabled(25u)); // still only UI preview
    CHECK(first.request_focused_toggle(menu,navigation,feed));
    CHECK(first.view().request && !first.view().request->enable);
    // The former module worker owns this channel. GUI thread cannot
    // take/ack requests itself even with the right request id.
    CHECK(!first.take_on_module_owner());
    CHECK(!first.acknowledge_on_module_owner(first.view().request->id,source,feed));
    first.retire();
    CHECK(first.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!first.request_focused_toggle(menu,navigation,feed));
    std::cout<<"R210_GUI_SOURCE_FOCUS_REQUEST_ONLY_NO_PREVIEW_ACK_PASS\n";

    GuiModuleControlHandoff disable;
    CHECK(disable.request_focused_toggle(menu,navigation,feed));
    CHECK(disable.view().request && !disable.view().request->enable);
    source.source_sequence=12u;
    source.modules[0].requested_enabled=false;
    source.modules[0].active_in_world=false;
    CHECK(admit_on_worker(disable,feed,source,true));
    CHECK(!disable.view().last_confirmed_active);
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());

    source.source_sequence=13u;
    source.world_ready=false;
    CHECK(feed.publish(source));
    GuiModuleControlHandoff worldless;
    CHECK(worldless.request_focused_toggle(menu,navigation,feed));
    source.source_sequence=14u;
    source.modules[0].requested_enabled=true;
    CHECK(admit_on_worker(worldless,feed,source,true));
    CHECK(worldless.view().phase==GuiModuleControlPhase::Acknowledged);
    CHECK(!worldless.view().last_confirmed_active);
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    std::cout<<"R210_REQUESTED_VS_ACTIVE_WORLDLESS_ACK_PASS\n";

    GuiModuleControlHandoff replay;
    CHECK(replay.request_focused_toggle(menu,navigation,feed));
    CHECK(!admit_on_worker(replay,feed,source,true)); // stale ack sequence
    CHECK(replay.view().phase==GuiModuleControlPhase::Retired);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==14u);
    std::cout<<"R210_REPLAY_ACK_RETIRES_HANDOFF_ONLY_PASS\n";

    ModuleArrayListFeed deniedFeed;
    ModuleArrayListSnapshot ready;
    ready.source_sequence=21u;ready.world_generation=11u;
    ready.world_ready=true;
    ready.modules={{"Sprint",false,false,11u}};
    CHECK(deniedFeed.publish(ready));
    GuiModuleControlHandoff denied;
    CHECK(denied.request_focused_toggle(menu,navigation,deniedFeed));
    CHECK(admit_on_worker(denied,deniedFeed,ready,false));
    CHECK(denied.view().phase==GuiModuleControlPhase::Denied);
    CHECK(deniedFeed.latest()->source_sequence==21u);
    // The next GUI request may be retried with real unchanged state.
    CHECK(denied.request_focused_toggle(menu,navigation,deniedFeed));
    denied.retire();
    deniedFeed.retire();

    ModuleArrayListFeed foreignFeed;
    CHECK(foreignFeed.publish(ready));
    GuiModuleControlHandoff foreign;
    bool acceptedElsewhere=true;
    std::thread other([&]{
        acceptedElsewhere=foreign.request_focused_toggle(
            menu,navigation,foreignFeed);
    });
    other.join();
    CHECK(!acceptedElsewhere);
    CHECK(foreign.view().phase==GuiModuleControlPhase::Idle);
    CHECK(navigation.select_tab(MenuTab::Combat));
    CHECK(!foreign.request_focused_toggle(menu,navigation,foreignFeed));
    foreign.retire();
    foreignFeed.retire();
    std::cout<<"R210_DENIAL_OWNER_THREAD_AND_UNSUPPORTED_FOCUS_PASS\n";

    // R245 original Move source order: No Jump Delay 21, No Slow 22,
    // Sprint 25. PR #2 R211 admits those three native controls only.
    r245_three_module_request_fixture("No Jump Delay",4u,21u,true);
    r245_three_module_request_fixture("No Slow",5u,22u,false);

    MenuState unsupported;
    MenuProfileBridge unsupportedProfile(unsupported);
    MenuNavigation unsupportedNav(unsupported,unsupportedProfile);
    CHECK(unsupportedNav.select_tab(MenuTab::Move));
    for(int i=0;i<9;i++)CHECK(unsupportedNav.apply(MenuNavAction::NextRow));
    CHECK(unsupportedNav.visible_focus() &&
          *unsupportedNav.visible_focus()==26u); // Strafe is not R211
    ModuleArrayListSnapshot unsupportedSource;
    unsupportedSource.source_sequence=41u;
    unsupportedSource.world_generation=5u;
    unsupportedSource.world_ready=true;
    unsupportedSource.modules={{"Strafe",false,false,5u}};
    ModuleArrayListFeed unsupportedFeed;
    CHECK(unsupportedFeed.publish(unsupportedSource));
    GuiModuleControlHandoff unsupportedControl;
    CHECK(!unsupportedControl.request_focused_toggle(
        unsupported,unsupportedNav,unsupportedFeed));
    CHECK(unsupportedControl.view().phase==GuiModuleControlPhase::Idle);
    std::cout<<"R245_THREE_MODULE_SOURCE_GUI_REQUEST_AND_ACK_PASS\n";
    r397_anti_debuff_native_gui_request_fixture();
    std::cout<<"R397_ANTI_DEBUFF_REAL_GUI_REQUEST_ACK_PASS\n";
    r427_world_transition_fixture();
    r430_predequeue_world_fence_fixture();
    post_dequeue_ack_owner_transaction_fixture();
    single_request_owner_delta_fixture();
    std::cout<<"R245_OTHER_MODULES_REMAIN_PREVIEW_ONLY_PASS\n";
}
