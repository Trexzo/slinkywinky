// R450: the exact first-party four-native owner and its independent
// Anti Debuff settings are one validated C++/JNI publication.
// Pure C++ test. No Minecraft JVM, hooks, game state or window required.
#include "slinkywinky/native_expanded_owner_effects_snapshot.hpp"
#include "slinkywinky/sprint_observation_preview.hpp"
#include <iostream>
#include <optional>
#include <stdexcept>
#include <string>
#include <thread>
#include <vector>

using namespace slinkywinky;
using namespace slinkywinky::reference_compat;
#define CHECK(x) do {if(!(x))throw std::runtime_error(\
    std::string("R450 line ")+std::to_string(__LINE__)+": " #x);}while(false)

static SprintObservedTick observed(
        std::uint64_t gen,std::uint64_t time,bool ready) {
    SprintObservedTick result{};
    result.observation.generation=gen;
    result.observation.time_ms=time;
    result.observation.flags=ready?3u:0u;
    result.update.player_present=ready;
    result.update.player_sprinting=ready;
    result.movement.player_present=ready;
    result.movement.speed=ready?0.1f:0.0f;
    result.movement.forward=ready?-0.2f:0.0f;
    result.movement.strafe=ready?0.1f:0.0f;
    return result;
}
struct ForgedOwner {
    std::uint64_t gen=7u;
    std::vector<ModuleControlState> states;
    SprintObservationPreview::AntiDebuffSettingsSnapshot effects{};
    ForgedOwner() {
        for(const auto name:kNativeOwnerProbeNames)
            states.push_back({std::string(name),false,false,false,gen});
        effects.world_generation=gen;
    }
    std::uint64_t generation() const {return gen;}
    std::optional<std::vector<ModuleControlState>>
    expanded_control_states() const {return states;}
    std::optional<SprintObservationPreview::AntiDebuffSettingsSnapshot>
    anti_debuff_settings() const {return effects;}
};
static void inconsistent_sources_fail_closed() {
    ForgedOwner source;
    CHECK(native_expanded_owner_effects_snapshot(source));
    source.states.pop_back();
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.states[0].canonical_name="Sprint";
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.states[1].world_generation=9u;
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.states[2].active_in_world=true;
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.effects.world_generation=8u;
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.states[3].settings_override=true;
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.effects.overridden=true;
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.effects.nausea=true; // Without any explicit owner override
    CHECK(!native_expanded_owner_effects_snapshot(source));
    source=ForgedOwner{};
    source.states[3].settings_override=true;
    source.effects.overridden=true;
    source.effects.nausea=true;
    source.states[3].requested_enabled=true;
    source.states[3].active_in_world=true;
    const auto valid=native_expanded_owner_effects_snapshot(source);
    CHECK(valid && valid->world_generation==7u &&
          valid->requested_mask==8u && valid->active_mask==8u &&
          valid->settings_override_mask==8u &&
          valid->anti_debuff_overridden &&
          !valid->blindness && valid->nausea);
    std::cout<<"R450_ATOMIC_FOUR_OWNER_NEGATIVE_CONTRACTS_PASS\n";
}
int main() {
    inconsistent_sources_fail_closed();
    SprintObservationPreview native;
    const auto initial=native_expanded_owner_effects_snapshot(native);
    CHECK(initial && initial->world_generation==0u &&
          initial->requested_mask==4u &&
          initial->active_mask==0u &&
          initial->settings_override_mask==0u &&
          !initial->anti_debuff_overridden);
    CHECK(native.request_module({"Anti Debuff",true}));
    CHECK(native.configure_anti_debuff(true,false));
    CHECK(native.observe(observed(60,9000,true)).admitted);
    const auto live=native_expanded_owner_effects_snapshot(native);
    CHECK(live && live->world_generation==60u &&
          (live->requested_mask&8u)!=0 &&
          (live->active_mask&8u)!=0 &&
          (live->settings_override_mask&8u)!=0 &&
          live->anti_debuff_overridden &&
          live->blindness && !live->nausea);
    CHECK(native.configure_anti_debuff(false,true));
    const auto opposite=native_expanded_owner_effects_snapshot(native);
    CHECK(opposite && opposite->world_generation==60u &&
          !opposite->blindness && opposite->nausea);
    CHECK(native.observe(observed(61,9001,false)).admitted);
    const auto absent=native_expanded_owner_effects_snapshot(native);
    CHECK(absent && absent->world_generation==61u &&
          (absent->requested_mask&8u)!=0 &&
          (absent->active_mask&8u)==0 &&
          absent->nausea && !absent->blindness);
    CHECK(native.observe(observed(62,9002,true)).admitted);
    const auto reentered=native_expanded_owner_effects_snapshot(native);
    CHECK(reentered && reentered->world_generation==62u &&
          (reentered->active_mask&8u)!=0 &&
          reentered->nausea && !reentered->blindness);
    bool foreign=false;
    std::thread outsider([&]{
        foreign=native_expanded_owner_effects_snapshot(native).has_value();
    });
    outsider.join();
    CHECK(!foreign);
    CHECK(native.shutdown());
    CHECK(!native_expanded_owner_effects_snapshot(native));
    std::cout<<"R450_NATIVE_ATOMIC_FOUR_OWNER_EFFECTS_REAL_SESSION_PASS "
             <<"transition=3 foreign=DENIED actions=0\n";
}
