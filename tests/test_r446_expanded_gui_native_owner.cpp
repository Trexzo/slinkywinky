// R446: the *real* first-party native four-state owner plus the existing
// three OFFLINE-only policy owners share the candidate C++ menu GUI handoff.
// No Minecraft hooks, native DLL injection, packets or game-field writes.
#include "slinkywinky/combined_module_owner_adapter.hpp"
#include "slinkywinky/gui_anti_debuff_settings_handoff.hpp"
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/module_runtime_roster.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/sprint_observation_preview.hpp"
#include <condition_variable>
#include <exception>
#include <iostream>
#include <mutex>
#include <stdexcept>
#include <string>
#include <thread>
#include <vector>

using namespace slinkywinky;
using namespace slinkywinky::reference_compat;
#define CHECK(x) do {if(!(x))throw std::runtime_error(\
    std::string("R446 line ")+std::to_string(__LINE__)+": " #x);}while(false)

static SprintObservedTick observation(
        std::uint64_t gen,std::uint64_t ms,bool ready,
        bool event18=false) {
    SprintObservedTick value{};
    value.observation.generation=gen;
    value.observation.time_ms=ms;
    value.observation.flags=ready?3u:0u;
    value.update.player_present=ready;
    value.movement.player_present=ready;
    if(ready) {
        value.update.player_sprinting=true;
        value.movement.speed=0.1f;
        value.movement.forward=-0.2f;
        value.movement.strafe=0.1f;
        if(event18) {
            value.anti_debuff=AntiDebuffInput{false,false,true};
            value.anti_debuff_event_authenticated=true;
        }
    }
    return value;
}
static const ModuleArrayListState& row(
        const ModuleArrayListSnapshot& value,const char* canonical) {
    for(const auto& item:value.modules)
        if(item.canonical_name==canonical)return item;
    throw std::runtime_error("R446 native owner source row missing");
}

static void request_and_ack(SprintObservationPreview& native,
        RecoveredSourcePolicyOwner& policy,
        CombinedModuleOwnerAdapter& combined,ModuleArrayListFeed& feed,
        std::uint64_t source_sequence,bool world_ready,
        MenuTab tab,const char* canonical,bool target) {
    std::mutex mutex;
    std::condition_variable cv;
    bool pending=false,complete=false;
    GuiModuleControlHandoff* handoff=nullptr;
    std::exception_ptr gui_error,owner_error;
    std::thread gui([&]{
        try {
            MenuState menu;
            MenuProfileBridge profile(menu);
            MenuNavigation navigation(menu,profile);
            CHECK(navigation.select_tab(tab));
            std::size_t steps=0;
            while((!navigation.visible_focus() ||
                   std::string(official_module_catalog()[
                       *navigation.visible_focus()].name)!=canonical) &&
                  steps++<67u)
                CHECK(navigation.apply(MenuNavAction::NextRow));
            CHECK(navigation.visible_focus());
            CHECK(std::string(official_module_catalog()[
                *navigation.visible_focus()].name)==canonical);
            GuiModuleControlHandoff channel;
            CHECK(channel.request_focused_toggle(
                menu,navigation,feed,source_sequence));
            auto requested=channel.view();
            CHECK(requested.phase==GuiModuleControlPhase::Pending);
            CHECK(requested.request && requested.request->id==1 &&
                  requested.request->canonical_name==canonical &&
                  requested.request->enable==target &&
                  requested.request->observed_source_sequence==source_sequence);
            // The preview may diverge; it NEVER authorizes native mutation.
            CHECK(menu.toggle_preview(*navigation.visible_focus()));
            {
                std::lock_guard<std::mutex> lock(mutex);
                handoff=&channel;pending=true;
            }
            cv.notify_all();
            {
                std::unique_lock<std::mutex> lock(mutex);
                cv.wait(lock,[&]{return complete;});
            }
            const auto response=channel.view();
            CHECK(response.phase==GuiModuleControlPhase::Acknowledged &&
                  response.last_confirmed_active==(target&&world_ready));
        }catch(...) {
            gui_error=std::current_exception();
            {
                std::lock_guard<std::mutex> lock(mutex);
                pending=true;
            }
            cv.notify_all();
        }
    });
    {
        std::unique_lock<std::mutex> lock(mutex);
        cv.wait(lock,[&]{return pending;});
    }
    if(!gui_error) {
        try {
            CHECK(handoff);
            CHECK(combined.apply_expanded_request_on_owner(
                native,policy,*handoff,feed,source_sequence+1u,world_ready));
            const auto value=feed.latest();
            CHECK(value && value->source_sequence==source_sequence+1u &&
                  value->modules.size()==7u);
            const auto& targetRow=row(*value,canonical);
            CHECK(targetRow.requested_enabled==target);
            CHECK(targetRow.active_in_world==(target&&world_ready));
            const auto report=make_module_runtime_roster(*value);
            CHECK(report && report->source_reported==7u &&
                  report->native_owner_reports==4u &&
                  report->offline_policy_reports==3u);
        }catch(...){owner_error=std::current_exception();}
    }
    {
        std::lock_guard<std::mutex> lock(mutex);
        complete=true;
    }
    cv.notify_all();
    gui.join();
    if(gui_error)std::rethrow_exception(gui_error);
    if(owner_error)std::rethrow_exception(owner_error);
}
static std::size_t widget(const char* label) {
    const auto& catalog=recovered_widget_catalog();
    for(std::size_t i=0;i<catalog.size();++i)
        if(std::string_view(catalog[i].module)=="Anti Debuff" &&
           std::string_view(catalog[i].group)=="Effects" &&
           std::string_view(catalog[i].label)==label &&
           catalog[i].kind==RecoveredWidgetKind::Boolean)return i;
    throw std::runtime_error("R447 missing recovered original effects widget");
}
static void request_setting_and_ack(
        SprintObservationPreview& native,ModuleArrayListFeed& module_feed,
        AntiDebuffGuiSettingsFeed& settings_feed,
        std::uint64_t revision,const char* label,bool expected_target,
        bool negative_probe=false) {
    std::mutex mutex;
    std::condition_variable cv;
    bool pending=false,complete=false;
    GuiAntiDebuffSettingsHandoff* handoff=nullptr;
    std::exception_ptr gui_error,owner_error;
    const auto widget_id=widget(label);
    std::thread gui([&]{
        try {
            MenuState menu;
            MenuProfileBridge profile(menu);
            MenuNavigation navigation(menu,profile);
            CHECK(navigation.select_tab(MenuTab::Visual));
            const auto& catalog=official_module_catalog();
            std::size_t found=catalog.size();
            for(std::size_t i=0;i<catalog.size();++i)
                if(std::string_view(catalog[i].name)=="Anti Debuff") {
                    found=i;break;
                }
            CHECK(found<catalog.size());
            for(unsigned steps=0;steps<67u &&
                (!navigation.visible_focus() ||
                 *navigation.visible_focus()!=found);++steps)
                CHECK(navigation.apply(MenuNavAction::NextRow));
            CHECK(navigation.visible_focus() &&
                  *navigation.visible_focus()==found);
            CHECK(menu.toggle_expanded(found));
            MenuRenderSession frames;
            CHECK(frames.attach(447u,900u,630u));
            auto frame=frames.next(menu,&profile,&navigation);
            CHECK(frame);
            const auto current=module_feed.latest();
            CHECK(current);
            CHECK(apply_all_native_owner_paint_receipts(
                *frame,module_feed,current->source_sequence));
            CHECK(apply_anti_debuff_settings_paint_receipt(
                *frame,module_feed,settings_feed,current->source_sequence));
            const auto flags=settings_feed.latest();
            CHECK(flags && flags->revision==revision);
            const auto selected=anti_debuff_source_boolean(widget_id);
            CHECK(selected);
            const bool before=*selected==AntiDebuffGuiSetting::Blindness?
                flags->blindness:flags->nausea;
            CHECK(before!=expected_target &&
                  frame->recovered_boolean_overrides[widget_id]==
                    std::optional<bool>(before));
            GuiAntiDebuffSettingsHandoff channel;
            MenuHit hit{};
            hit.kind=MenuHitKind::RecoveredBooleanPreview;
            hit.tab=MenuTab::Visual;
            hit.catalog_index=found;
            hit.control_index=widget_id;
            if(negative_probe) {
                auto forged=*frame;
                forged.recovered_boolean_overrides[widget_id]=!before;
                CHECK(!channel.request_painted_boolean_toggle(
                    menu,navigation,forged,hit,module_feed,settings_feed,
                    current->source_sequence));
                hit.control_index=widget("Nausea");
                if(std::string_view(label)=="Nausea")
                    hit.control_index=widget("Blindness");
                CHECK(!channel.request_painted_boolean_toggle(
                    menu,navigation,*frame,hit,module_feed,settings_feed,
                    current->source_sequence+1u));
                // A source control index from a different module or
                // widget kind must not be mistaken for either Effect.
                hit.control_index=0u; // Aim Assist Mode / dropdown
                CHECK(!channel.request_painted_boolean_toggle(
                    menu,navigation,*frame,hit,module_feed,settings_feed,
                    current->source_sequence));
                hit.control_index=widget_id;
                hit.catalog_index=0u; // forged module row
                CHECK(!channel.request_painted_boolean_toggle(
                    menu,navigation,*frame,hit,module_feed,settings_feed,
                    current->source_sequence));
                hit.catalog_index=found;
                CHECK(channel.phase()==GuiModuleControlPhase::Idle);
            }
            CHECK(channel.request_painted_boolean_toggle(
                menu,navigation,*frame,hit,module_feed,settings_feed,
                current->source_sequence));
            CHECK(channel.phase()==GuiModuleControlPhase::Pending);
            CHECK(!menu.recovered_boolean_override(widget_id).has_value());
            {
                std::lock_guard<std::mutex> lock(mutex);
                handoff=&channel;pending=true;
            }
            cv.notify_all();
            {
                std::unique_lock<std::mutex> lock(mutex);
                cv.wait(lock,[&]{return complete;});
            }
            CHECK(channel.phase()==GuiModuleControlPhase::Acknowledged);
            // The local GUI preview never becomes an authority receipt.
            CHECK(!menu.recovered_boolean_override(widget_id));
            CHECK(frames.detach());
        }catch(...) {
            gui_error=std::current_exception();
            {
                std::lock_guard<std::mutex> lock(mutex);pending=true;
            }
            cv.notify_all();
        }
    });
    {
        std::unique_lock<std::mutex> lock(mutex);
        cv.wait(lock,[&]{return pending;});
    }
    if(!gui_error) {
        try {
            CHECK(handoff);
            const auto current=module_feed.latest();
            CHECK(current && !current->modules.empty());
            CHECK(apply_gui_anti_debuff_settings_on_owner(
                native,*handoff,module_feed,settings_feed,revision+1u));
            const auto state=native.anti_debuff_settings();
            const auto confirmed=settings_feed.latest();
            CHECK(state && confirmed && confirmed->revision==revision+1u &&
                  confirmed->source_sequence==current->source_sequence);
            CHECK((std::string_view(label)=="Blindness"?
                    state->blindness:state->nausea)==expected_target);
            CHECK(confirmed->blindness==state->blindness &&
                  confirmed->nausea==state->nausea);
            CHECK(module_feed.latest()->source_sequence==
                  current->source_sequence);
        }catch(...){owner_error=std::current_exception();}
    }
    {
        std::lock_guard<std::mutex> lock(mutex);complete=true;
    }
    cv.notify_all();gui.join();
    if(gui_error)std::rethrow_exception(gui_error);
    if(owner_error)std::rethrow_exception(owner_error);
}
// A GUI gesture for settings revision 1 is permanently stale as soon as
// the authoritative module source advances to sequence 701. The owner
// rejects it BEFORE configure_anti_debuff and keeps the healthy feed.
static void stale_settings_source_negative() {
    SprintObservationPreview native;
    RecoveredSourcePolicyOwner policy;
    CombinedModuleOwnerAdapter combined;
    ModuleArrayListFeed source;
    AntiDebuffGuiSettingsFeed settings;
    CHECK(native.observe(observation(51u,1000u,true)).admitted);
    CHECK(native.configure_anti_debuff(true,true));
    CHECK(policy.transition(51u,true));
    CHECK(combined.publish_expanded_on_owner(
        native,policy,source,700u,true));
    CHECK(settings.publish_on_owner(native,source,1u));
    std::mutex mutex;
    std::condition_variable cv;
    bool pending=false,complete=false;
    GuiAntiDebuffSettingsHandoff* channel=nullptr;
    std::exception_ptr gui_error;
    std::thread gui([&]{
        try {
            MenuState menu;
            MenuProfileBridge profile(menu);
            MenuNavigation navigation(menu,profile);
            CHECK(navigation.select_tab(MenuTab::Visual));
            const auto& catalog=official_module_catalog();
            std::size_t module=catalog.size();
            for(std::size_t i=0;i<catalog.size();++i)
                if(std::string_view(catalog[i].name)=="Anti Debuff")
                    module=i;
            CHECK(module<catalog.size());
            for(unsigned steps=0;steps<67u &&
                (!navigation.visible_focus() ||
                 *navigation.visible_focus()!=module);++steps)
                CHECK(navigation.apply(MenuNavAction::NextRow));
            CHECK(menu.toggle_expanded(module));
            MenuRenderSession frames;
            CHECK(frames.attach(447u,900u,630u));
            auto frame=frames.next(menu,&profile,&navigation);
            CHECK(frame);
            CHECK(apply_all_native_owner_paint_receipts(
                *frame,source,700u));
            CHECK(apply_anti_debuff_settings_paint_receipt(
                *frame,source,settings,700u));
            MenuHit hit{};
            hit.kind=MenuHitKind::RecoveredBooleanPreview;
            hit.tab=MenuTab::Visual;
            hit.catalog_index=module;
            hit.control_index=widget("Blindness");
            GuiAntiDebuffSettingsHandoff handoff;
            CHECK(handoff.request_painted_boolean_toggle(
                menu,navigation,*frame,hit,source,settings,700u));
            {
                std::lock_guard<std::mutex> guard(mutex);
                channel=&handoff;pending=true;
            }
            cv.notify_all();
            {
                std::unique_lock<std::mutex> lock(mutex);
                cv.wait(lock,[&]{return complete;});
            }
            CHECK(handoff.phase()==GuiModuleControlPhase::Retired);
            CHECK(frames.detach());
        }catch(...) {
            gui_error=std::current_exception();
            {
                std::lock_guard<std::mutex> guard(mutex);
                pending=true;
            }
            cv.notify_all();
        }
    });
    {
        std::unique_lock<std::mutex> lock(mutex);
        cv.wait(lock,[&]{return pending;});
    }
    bool rejected=false;
    if(!gui_error) {
        auto updated=*source.latest();
        updated.source_sequence=701u;
        CHECK(source.publish(updated));
        CHECK(channel);
        rejected=!apply_gui_anti_debuff_settings_on_owner(
            native,*channel,source,settings,2u);
        CHECK(native.anti_debuff_settings()->blindness &&
              native.anti_debuff_settings()->nausea);
        CHECK(!source.retired() && source.latest() &&
              source.latest()->source_sequence==701u);
        CHECK(settings.latest() && settings.latest()->revision==1u);
    }
    {
        std::lock_guard<std::mutex> guard(mutex);complete=true;
    }
    cv.notify_all();gui.join();
    if(gui_error)std::rethrow_exception(gui_error);
    CHECK(rejected);
    CHECK(settings.retire_on_owner());
    CHECK(combined.retire_on_owner(source));
    CHECK(native.shutdown() && policy.retire());
    std::cout<<"R447_STALE_SETTINGS_SOURCE_REJECTED_BEFORE_NATIVE_MUTATION_PASS\n";
}
int main() {
    stale_settings_source_negative();
    SprintObservationPreview native;
    RecoveredSourcePolicyOwner policy;
    CombinedModuleOwnerAdapter combined;
    ModuleArrayListFeed feed;
    CHECK(native.observe(observation(40,1000,true)).admitted);
    CHECK(policy.transition(40,true));
    CHECK(combined.publish_expanded_on_owner(native,policy,feed,100,true));
    auto snapshot=feed.latest();
    CHECK(snapshot && snapshot->modules.size()==7u &&
          !row(*snapshot,"Anti Debuff").requested_enabled &&
          row(*snapshot,"Sprint").requested_enabled);
    auto roster=make_module_runtime_roster(*snapshot);
    CHECK(roster && roster->source_reported==7u &&
          roster->native_registered==66u &&
          roster->native_owner_reports==4u &&
          roster->offline_policy_reports==3u);
    // A six-state legacy publication cannot switch a seven-state native
    // GUI channel after admission. The valid seven-state source survives.
    CHECK(!combined.publish_on_owner(native,policy,feed,101,true));
    CHECK(!combined.retired() && !feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==100u &&
          feed.latest()->modules.size()==7u);
    std::cout<<"R446_FOUR_NATIVE_PLUS_THREE_OFFLINE_FEED_PASS\n";

    std::uint64_t sequence=100;
    request_and_ack(native,policy,combined,feed,sequence++,true,
                    MenuTab::Visual,"Anti Debuff",true);
    CHECK(native.control_state("Anti Debuff")->active_in_world);
    CHECK(native.configure_anti_debuff(true,true));
    AntiDebuffGuiSettingsFeed effectsFeed;
    CHECK(effectsFeed.publish_on_owner(native,feed,1u));
    request_setting_and_ack(native,feed,effectsFeed,1u,
                            "Blindness",false,true);
    request_setting_and_ack(native,feed,effectsFeed,2u,
                            "Nausea",false,true);
    CHECK(!native.anti_debuff_settings()->blindness &&
          !native.anti_debuff_settings()->nausea);
    request_setting_and_ack(native,feed,effectsFeed,3u,
                            "Blindness",true);
    request_setting_and_ack(native,feed,effectsFeed,4u,
                            "Nausea",true);
    CHECK(effectsFeed.latest() && effectsFeed.latest()->revision==5u &&
          effectsFeed.latest()->blindness && effectsFeed.latest()->nausea);
    std::cout<<"R447_CPP_SOURCE_EFFECT_WIDGET_TO_NATIVE_OWNER_ACK_PASS\n";
    CHECK(native.configure_anti_debuff(true,false));
    auto value=native.observe(observation(40,1001,true,true));
    CHECK(value.admitted && value.anti_debuff &&
          value.anti_debuff->proposed_blindness_duration.has_value() &&
          !value.anti_debuff->proposed_time_in_portal.has_value());
    request_and_ack(native,policy,combined,feed,sequence++,true,
                    MenuTab::Move,"No Slow",true);
    request_and_ack(native,policy,combined,feed,sequence++,true,
                    MenuTab::Move,"Safe Walk",true);
    CHECK(policy.selected(RecoveredSourceModule::SafeWalk));
    request_and_ack(native,policy,combined,feed,sequence++,true,
                    MenuTab::Visual,"Anti Debuff",false);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);
    value=native.observe(observation(40,1002,true,true));
    CHECK(value.admitted && !value.anti_debuff);
    std::cout<<"R446_CPP_GUI_ANTIDEBUFF_TOGGLE_ACTUAL_NATIVE_OWNER_PASS\n";

    // Disabled modules remain selected only when requested. A new world
    // must publish new generation data; old active flags never leak.
    CHECK(native.observe(observation(41,1003,false)).admitted);
    CHECK(policy.transition(41,false));
    CHECK(combined.publish_expanded_on_owner(native,policy,feed,105,false));
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());
    CHECK(row(*feed.latest(),"No Slow").requested_enabled);
    request_and_ack(native,policy,combined,feed,105,false,
                    MenuTab::Visual,"Anti Debuff",true);
    CHECK(native.control_state("Anti Debuff")->requested_enabled &&
          !native.control_state("Anti Debuff")->active_in_world);
    CHECK(native.configure_anti_debuff(false,true));
    CHECK(native.observe(observation(42,1004,true,true)).admitted);
    CHECK(policy.transition(42,true));
    CHECK(combined.publish_expanded_on_owner(native,policy,feed,107,true));
    const auto settings=native.anti_debuff_settings();
    CHECK(settings && settings->overridden &&
          !settings->blindness && settings->nausea &&
          settings->world_generation==42u);
    const auto newWorld=native.observe(observation(42,1005,true,true));
    CHECK(newWorld.admitted && newWorld.anti_debuff &&
          !newWorld.anti_debuff->proposed_blindness_duration.has_value() &&
          newWorld.anti_debuff->proposed_time_in_portal.has_value() &&
          newWorld.anti_debuff->proposed_prev_time_in_portal.has_value());
    CHECK(row(*feed.latest(),"Anti Debuff").active_in_world);
    std::cout<<"R446_CPP_GUI_ANTIDEBUFF_SELECTION_AND_OPTIONS_WORLD_REENTRY_PASS\n";

    bool foreign=false;
    std::thread outsider([&]{
        foreign=combined.publish_expanded_on_owner(
            native,policy,feed,108,true);
    });
    outsider.join();
    CHECK(!foreign && !combined.retired() && !feed.retired());
    CHECK(policy.transition(43,false)); // Native owner remains generation42.
    CHECK(!combined.publish_expanded_on_owner(
        native,policy,feed,108,false));
    CHECK(combined.retired() && feed.retired() && !feed.latest());
    CHECK(native.shutdown() && policy.retire());
    std::cout<<"R446_EXPANDED_OWNER_FAILURE_QUARANTINES_CROSS_GENERATION_FEED_PASS\n";
}
