#include "slinkywinky/sprint_observation_preview.hpp"
#include <iostream>
#include <stdexcept>
#include <string>
#include <thread>

using namespace slinkywinky;
using namespace slinkywinky::reference_compat;

static void require(bool value, const char* expression, int line) {
    if (!value) throw std::runtime_error(
        "R388 line " + std::to_string(line) + ": " + expression);
}
#define CHECK(expression) require(static_cast<bool>(expression), #expression, __LINE__)

static SprintObservedTick frame(std::uint64_t generation, std::uint64_t ms,
                                bool in_world, bool authenticated) {
    SprintObservedTick t{};
    t.observation.generation = generation;
    t.observation.time_ms = ms;
    t.observation.flags = in_world ? 3u : 0u;
    t.update.player_present = in_world;
    t.movement.player_present = in_world;
    if (in_world) {
        t.anti_debuff = AntiDebuffInput{false, false, true};
        t.anti_debuff_event_authenticated = authenticated;
    }
    return t;
}

int main() {
    SprintObservationPreview native;
    // R211's existing Java/JNI three-row interface must not drift.
    auto legacy = native.control_states();
    CHECK(legacy && legacy->size() == 3);
    auto expanded = native.expanded_control_states();
    CHECK(expanded && expanded->size() == 4);
    CHECK(expanded->back().canonical_name == "Anti Debuff");
    CHECK(!expanded->back().requested_enabled);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);
    CHECK(!native.request_module({"AntiDebuff",true}));
    const auto initial_settings=native.anti_debuff_settings();
    CHECK(initial_settings && !initial_settings->overridden &&
          !initial_settings->blindness && !initial_settings->nausea &&
          initial_settings->world_generation==0);

    auto sample = frame(1,1000,true,true);
    auto received = native.observe(sample);
    CHECK(received.admitted && received.world_ready);
    CHECK(!received.anti_debuff);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);

    CHECK(native.request_module({"Anti Debuff",true}));
    CHECK(native.configure_anti_debuff(true,false));
    const auto blindness_settings=native.anti_debuff_settings();
    CHECK(blindness_settings && blindness_settings->overridden &&
          blindness_settings->blindness && !blindness_settings->nausea &&
          blindness_settings->world_generation==1);
    CHECK(native.control_state("Anti Debuff")->settings_override);
    CHECK(native.control_state("Anti Debuff")->active_in_world);
    sample = frame(1,1001,true,true);
    received = native.observe(sample);
    CHECK(received.admitted && received.anti_debuff.has_value());
    CHECK(received.anti_debuff->proposed_blindness_duration.has_value());
    CHECK(*received.anti_debuff->proposed_blindness_duration == 0);
    CHECK(!received.anti_debuff->proposed_time_in_portal.has_value());
    CHECK(!received.anti_debuff->proposed_prev_time_in_portal.has_value());

    // No source-event-18 admission => no native acceptance, no callback.
    sample = frame(1,1002,true,false);
    received = native.observe(sample);
    CHECK(!received.admitted && !received.anti_debuff);
    sample = frame(1,1002,true,true);
    received = native.observe(sample);
    CHECK(received.admitted && received.anti_debuff.has_value());

    CHECK(native.configure_anti_debuff(false,true));
    const auto nausea_settings=native.anti_debuff_settings();
    CHECK(nausea_settings && nausea_settings->overridden &&
          !nausea_settings->blindness && nausea_settings->nausea &&
          nausea_settings->world_generation==1);
    sample = frame(1,1003,true,true);
    received = native.observe(sample);
    CHECK(received.admitted && received.anti_debuff.has_value());
    CHECK(!received.anti_debuff->proposed_blindness_duration.has_value());
    CHECK(received.anti_debuff->proposed_time_in_portal.has_value());
    CHECK(received.anti_debuff->proposed_prev_time_in_portal.has_value());
    CHECK(*received.anti_debuff->proposed_time_in_portal == 0.0f);
    CHECK(*received.anti_debuff->proposed_prev_time_in_portal == 0.0f);

    CHECK(native.request_module({"Anti Debuff",false}));
    sample = frame(1,1004,true,true);
    received = native.observe(sample);
    CHECK(received.admitted && !received.anti_debuff);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);

    CHECK(native.observe(frame(2,1005,false,false)).admitted);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);
    CHECK(native.request_module({"Anti Debuff",true}));
    CHECK(native.control_state("Anti Debuff")->requested_enabled);
    CHECK(!native.control_state("Anti Debuff")->active_in_world);
    received = native.observe(frame(3,1006,true,true));
    CHECK(received.admitted && received.session_transition);
    CHECK(received.anti_debuff.has_value());
    CHECK(!received.anti_debuff->proposed_blindness_duration.has_value());
    CHECK(received.anti_debuff->proposed_time_in_portal.has_value());
    CHECK(native.control_state("Anti Debuff")->world_generation == 3);
    const auto retained_settings=native.anti_debuff_settings();
    CHECK(retained_settings && retained_settings->overridden &&
          !retained_settings->blindness && retained_settings->nausea &&
          retained_settings->world_generation==3);

    bool foreign = false;
    std::thread thread([&]{
        foreign = !native.request_module({"Anti Debuff",false}) &&
                  !native.configure_anti_debuff(true,true) &&
                  !native.control_state("Anti Debuff") &&
                  !native.anti_debuff_settings().has_value() &&
                  !native.expanded_control_states().has_value();
    });
    thread.join();
    CHECK(foreign && native.control_state("Anti Debuff")->active_in_world);

    CHECK(native.shutdown());
    CHECK(!native.expanded_control_states());
    CHECK(!native.request_module({"Anti Debuff",true}));
    CHECK(!native.configure_anti_debuff(true,true));
    CHECK(!native.anti_debuff_settings().has_value());
    CHECK(!native.observe(frame(4,1007,true,true)).admitted);
    std::cout << "R443_NATIVE_ANTI_DEBUFF_SETTINGS_SNAPSHOT_PASS "
                 "default=OFF owner=1 generation=3 foreign=DENIED\n";
    std::cout << "R388_NATIVE_ANTI_DEBUFF_OWNER_PASS modules=4 "
                 "legacyJNI=3 event18=EXTERNAL_ADMISSION_REQUIRED "
                 "typed_proposal=1 lifecycle=1 gameplay_writes=0\n";
}
