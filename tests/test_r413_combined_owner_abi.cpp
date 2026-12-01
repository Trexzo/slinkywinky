// R413: protect the immutable 3-native + 3-offline owner wire contract.
// A fourth GUI control is a DIFFERENT JNI capability, never an additional
// row in the legacy R211 native owner. Offline integration only.
#include "slinkywinky/combined_module_owner_adapter.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/module_control_contract.hpp"
#include "slinkywinky/module_runtime_roster.hpp"
#include <algorithm>
#include <cstdint>
#include <iostream>
#include <optional>
#include <stdexcept>
#include <string>
#include <string_view>
#include <utility>
#include <vector>

using namespace slinkywinky;
#define REQUIRE(x) do { if(!(x)) throw std::runtime_error( \
    std::string("R413 line ")+std::to_string(__LINE__)+": " #x); } while(false)

struct LegacyNativeFixture {
    std::uint64_t gen=7u;
    std::vector<ModuleControlState> states;
    LegacyNativeFixture() {
        for(const auto name:kLegacyThreeOwnerNames)
            states.push_back({std::string(name),false,false,false,gen});
    }
    std::uint64_t generation() const noexcept { return gen; }
    std::optional<std::vector<ModuleControlState>> control_states() const {
        return states;
    }
    bool request_module(ModuleControlRequest request) {
        const auto it=std::find_if(states.begin(),states.end(),
            [&request](const ModuleControlState& state) {
                return std::string_view(state.canonical_name)==
                       request.canonical_name;
            });
        if(it==states.end())return false;
        it->requested_enabled=request.enable;
        it->active_in_world=request.enable;
        return true;
    }
};

static void check_valid_roster() {
    LegacyNativeFixture native;
    RecoveredSourcePolicyOwner policy;
    CombinedModuleOwnerAdapter adapter;
    ModuleArrayListFeed feed;
    REQUIRE(policy.transition(7u,true));
    REQUIRE(adapter.publish_on_owner(native,policy,feed,100u,true));
    const auto snap=feed.latest();
    REQUIRE(snap && snap->world_generation==7u &&
            snap->world_ready && snap->modules.size()==6u);
    REQUIRE(kNativeOwnerProbeNames.size()==4u &&
            kLegacyThreeOwnerNames.size()==3u);
    for(std::size_t i=0;i<kLegacyThreeOwnerNames.size();++i)
        REQUIRE(snap->modules[i].canonical_name==kLegacyThreeOwnerNames[i]);
    for(std::size_t i=0;i<kOfflinePolicyNames.size();++i)
        REQUIRE(snap->modules[i+3u].canonical_name==kOfflinePolicyNames[i]);
    REQUIRE(std::none_of(snap->modules.begin(),snap->modules.end(),
        [](const ModuleArrayListState& row){
            return row.canonical_name=="Anti Debuff";
        }));
    const auto roster=make_module_runtime_roster(*snap);
    REQUIRE(roster && roster->native_registered==66u &&
            roster->source_reported==6u &&
            roster->native_owner_reports==3u &&
            roster->offline_policy_reports==3u);
    // The global GUI catalogue is not a license to make a fourth
    // unreported legacy-owner control request.
    REQUIRE(module_control_capability("Anti Debuff")==
            ModuleControlCapability::NativeOwnerProbe);
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    REQUIRE(nav.select_tab(MenuTab::Visual));
    const auto& catalog=official_module_catalog();
    const auto found=std::find_if(catalog.begin(),catalog.end(),
        [](const MenuModule& row){return
            std::string_view(row.name)=="Anti Debuff";});
    REQUIRE(found!=catalog.end());
    const auto index=static_cast<std::size_t>(found-catalog.begin());
    for(std::size_t i=0;i<catalog.size() &&
        (!nav.visible_focus() || *nav.visible_focus()!=index);++i)
        REQUIRE(nav.apply(MenuNavAction::NextRow));
    REQUIRE(nav.visible_focus() && *nav.visible_focus()==index);
    GuiModuleControlHandoff handoff;
    REQUIRE(!handoff.request_focused_toggle(menu,nav,feed,100u));
    REQUIRE(handoff.view().phase==GuiModuleControlPhase::Idle);
    REQUIRE(!feed.retired() && feed.latest()->source_sequence==100u);
    REQUIRE(policy.retire());
    REQUIRE(adapter.retire_on_owner(feed));
    std::cout<<"R413_THREE_NATIVE_PLUS_THREE_OFFLINE_ABI_PASS\n";
    std::cout<<"R413_FOURTH_GUI_NAME_UNREPORTED_AND_UNREQUESTABLE_PASS\n";
}

static void check_invalid_sizes_and_identities() {
    for(int variation=0;variation<4;++variation) {
        LegacyNativeFixture native;
        if(variation==0)native.states.push_back({
            "Anti Debuff",false,false,false,7u});
        if(variation==1)native.states.pop_back();
        if(variation==2)std::swap(
            native.states[0].canonical_name,
            native.states[1].canonical_name);
        if(variation==3)
            native.states[1].canonical_name="Anti Debuff";
        RecoveredSourcePolicyOwner policy;
        CombinedModuleOwnerAdapter adapter;
        ModuleArrayListFeed feed;
        REQUIRE(policy.transition(7u,true));
        REQUIRE(!adapter.publish_on_owner(native,policy,feed,10u,true));
        REQUIRE(adapter.retired() && feed.retired() && !feed.latest());
        REQUIRE(policy.retire());
    }
    std::cout<<"R413_LEGACY_NATIVE_ABI_LENGTH_ORDER_NEGATIVES_PASS\n";
}
int main() {
    check_valid_roster();
    check_invalid_sizes_and_identities();
}
