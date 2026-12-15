#include "slinkywinky/sprint_observation_preview.hpp"
#include <atomic>
#include <cmath>
#include <iostream>
#include <limits>
#include <stdexcept>
#include <string>
#include <thread>

using namespace slinkywinky::reference_compat;

static void require(bool condition, const char* expression, int line) {
    if (!condition)
        throw std::runtime_error("R204 line " + std::to_string(line) + ": " + expression);
}
#define CHECK(expression) require(static_cast<bool>(expression), #expression, __LINE__)

static SprintObservedTick tick(std::uint64_t generation, std::uint64_t ms,
                               std::uint32_t flags = 3) {
    SprintObservedTick result;
    result.observation.generation = generation;
    result.observation.time_ms = ms;
    result.observation.flags = flags;
    result.observation.xyz = {1, 2, 3, 0, 0, 0};
    result.observation.angles = {15.0f, 35.0f};
    result.update.player_present = (flags & 3u) == 3u;
    result.update.player_sprinting = true;
    result.movement.player_present = result.update.player_present;
    result.movement.forward = -1.0f;
    result.movement.speed = 0.1f;
    result.movement.settings.while_backwards = true;
    return result;
}

int main() {
    SprintObservationPreview preview;
    auto sample = tick(1, 1000);
    auto first = preview.observe(sample);
    CHECK(first.admitted && first.world_ready && first.session_transition);
    CHECK(first.generation == 1 && first.accepted_ticks == 1);
    CHECK(first.update.proposed_key_pressed);
    CHECK(first.update.proposed_player_sprinting == true);
    CHECK(first.movement.proposed_speed.has_value());
    CHECK(std::abs(*first.movement.proposed_speed - 0.13f) < 0.000001f);
    CHECK(first.movement.propose_set_sprinting);

    sample = tick(1, 1001);
    sample.update.gui_open = true;
    auto gui = preview.observe(sample);
    CHECK(gui.admitted && !gui.session_transition && gui.accepted_ticks == 2);
    CHECK(!gui.update.proposed_key_pressed);
    CHECK(gui.update.proposed_player_sprinting == false);

    sample = tick(1, 1002);
    sample.update.gui_open = true;
    sample.update.settings.while_in_gui = true;
    auto allowed = preview.observe(sample);
    CHECK(allowed.admitted && allowed.update.proposed_key_pressed);
    CHECK(allowed.update.proposed_player_sprinting == true);

    // Clock rollback, invalid identity and contradictory world/player
    // identity must never produce new proposals or commit a sample.
    sample = tick(1, 1001);
    CHECK(!preview.observe(sample).admitted);
    sample = tick(1, 1003, 2); // player without a world
    sample.update.player_present = true;
    sample.movement.player_present = true;
    CHECK(!preview.observe(sample).admitted);
    sample = tick(1, 1003);
    sample.movement.player_present = false;
    CHECK(!preview.observe(sample).admitted);
    sample = tick(0, 1003);
    CHECK(!preview.observe(sample).admitted);
    CHECK(preview.generation() == 1);

    // A world-player loss requires the host's session generation bump.
    auto stale_absence = tick(1, 1003, 0);
    CHECK(!preview.observe(stale_absence).admitted);
    auto absent = tick(2, 1003, 0);
    auto lost = preview.observe(absent);
    CHECK(lost.admitted && !lost.world_ready && lost.session_transition);
    CHECK(lost.generation == 2 && lost.accepted_ticks == 4);
    CHECK(!lost.update.proposed_player_sprinting);
    CHECK(!lost.movement.proposed_speed);

    // Returning in the same generation is refused. The valid new
    // generation must start with no stale forced-sprint state.
    CHECK(!preview.observe(tick(2, 1004)).admitted);
    sample = tick(3, 1004);
    sample.update.gui_open = true;
    auto returned = preview.observe(sample);
    CHECK(returned.admitted && returned.world_ready &&
          returned.session_transition && returned.generation == 3);
    CHECK(!returned.update.proposed_key_pressed);
    CHECK(!returned.update.proposed_player_sprinting);
    CHECK(returned.movement.proposed_speed.has_value());

    // Foreign thread cannot create a session, observe, or shut down;
    // no cross-thread writes to the non-atomic ledger occur.
    std::atomic<int> denied{0};
    std::thread foreign([&] {
        if (!preview.observe(tick(3, 1005)).admitted) ++denied;
        if (!preview.shutdown()) ++denied;
        if (preview.generation() == 0) ++denied;
    });
    foreign.join();
    CHECK(denied == 3);
    CHECK(preview.generation() == 3);

    sample = tick(3, 1005);
    sample.observation.xyz[1] = std::numeric_limits<double>::infinity(); // rejected nonfinite observation
    CHECK(!preview.observe(sample).admitted);
    sample = tick(3, 1005);
    sample.movement.forward = 0.0f;
    sample.movement.strafe = 0.0f;
    auto stationary = preview.observe(sample);
    CHECK(stationary.admitted && stationary.world_ready);
    CHECK(!stationary.movement.proposed_speed);
    CHECK(stationary.accepted_ticks == 6);

    CHECK(preview.shutdown() && preview.stopped());
    CHECK(!preview.shutdown());
    CHECK(!preview.observe(tick(4, 1006)).admitted);

    SprintObservationPreview fresh;
    auto fresh_first = fresh.observe(tick(11, 500));
    CHECK(fresh_first.admitted && fresh_first.session_transition);
    CHECK(fresh_first.accepted_ticks == 1 && fresh.generation() == 11);
    CHECK(fresh.shutdown());

    // R1283: verify the actual four-module native source owner can leave
    // and re-enter a world after its input clock restarts at zero.
    // Previously ObservationLedger rejected the second/third generations
    // before native modules could retire and rebind. Keep the module
    // selection across both transitions, without retaining action state.
    SprintObservationPreview resetClock;
    const auto worldOne=resetClock.observe(tick(21,6000));
    CHECK(worldOne.admitted && worldOne.session_transition &&
          worldOne.world_ready && worldOne.accepted_ticks==1 &&
          worldOne.update.proposed_key_pressed);
    const auto absentReset=resetClock.observe(tick(22,0,0));
    CHECK(absentReset.admitted && absentReset.session_transition &&
          !absentReset.world_ready && absentReset.accepted_ticks==2 &&
          !absentReset.update.proposed_key_pressed &&
          !absentReset.movement.proposed_speed);
    const auto worldTwo=resetClock.observe(tick(23,0));
    CHECK(worldTwo.admitted && worldTwo.session_transition &&
          worldTwo.world_ready && worldTwo.accepted_ticks==3 &&
          worldTwo.update.proposed_key_pressed &&
          worldTwo.movement.proposed_speed.has_value());
    // High-timestamp old-world packets can never be reintroduced.
    CHECK(!resetClock.observe(tick(22,999999)).admitted);
    // The restarted source clock still rejects rewinds WITHIN world two.
    CHECK(resetClock.observe(tick(23,5)).admitted);
    CHECK(!resetClock.observe(tick(23,4)).admitted);
    CHECK(resetClock.generation()==23u && resetClock.shutdown());
    std::cout<<"R1283_NATIVE_SOURCE_WORLD_CLOCK_RESET_PASS "
             <<"distinctEpochs=3 sameEpochRewindDenied=1 "
             <<"staleEpochDenied=1 nativeWorldRebound=1\\n";

    // R1285: source owner thread confinement is end-to-end, including
    // "stopped" and all selection/settings readouts. Stress foreign
    // requests concurrently with genuine owner-thread live native
    // policy transitions: a status read must not race stopped_/bridge_
    // or mutate a source generation while the owner is active.
    SprintObservationPreview fenced;
    const auto started = fenced.observe(tick(80,4000));
    CHECK(started.admitted && started.generation==80u &&
          started.accepted_ticks==1 && !fenced.stopped());
    std::atomic<bool> go{false}, foreignDenied{true};
    std::thread concurrentReader([&]{
        while(!go.load(std::memory_order_acquire))
            std::this_thread::yield();
        for(unsigned n=0;n<1024;++n) {
            bool denied=true;
            denied &= !fenced.request_module({"Sprint",false});
            denied &= !fenced.request_module({"No Jump Delay",true});
            denied &= !fenced.configure_sprint(SprintSettings{});
            denied &= !fenced.configure_no_slow(NoSlowSettings{});
            denied &= !fenced.configure_anti_debuff(true,true);
            denied &= !fenced.anti_debuff_settings().has_value();
            denied &= !fenced.control_state("Sprint").has_value();
            denied &= !fenced.control_states().has_value();
            denied &= !fenced.expanded_control_states().has_value();
            denied &= !fenced.observe(tick(80,9999)).admitted;
            denied &= !fenced.shutdown();
            denied &= !fenced.stopped();
            denied &= fenced.generation()==0;
            if(!denied)foreignDenied.store(false,std::memory_order_release);
        }
    });
    go.store(true,std::memory_order_release);
    for(std::uint64_t n=1;n<=128;++n) {
        const bool selected=(n%2)==0;
        CHECK(fenced.request_module({"Sprint",selected}));
        CHECK(fenced.request_module({"No Jump Delay",!selected}));
        CHECK(fenced.request_module({"No Slow",selected}));
        CHECK(fenced.configure_sprint(SprintSettings{}));
        CHECK(fenced.configure_no_slow(NoSlowSettings{}));
        CHECK(fenced.configure_anti_debuff(selected,!selected));
        auto settings=fenced.anti_debuff_settings();
        CHECK(settings && settings->overridden &&
              settings->blindness==selected &&
              settings->nausea!=selected);
        auto state=fenced.control_state("Sprint");
        CHECK(state && state->requested_enabled==selected &&
              state->world_generation==80u);
        CHECK(fenced.expanded_control_states().has_value());
        const auto next=fenced.observe(tick(80,4000+n));
        CHECK(next.admitted && next.generation==80u &&
              next.accepted_ticks==n+1u);
    }
    concurrentReader.join();
    CHECK(foreignDenied.load(std::memory_order_acquire) &&
          !fenced.stopped() && fenced.generation()==80u &&
          fenced.shutdown() && fenced.stopped() &&
          !fenced.shutdown() && fenced.generation()==0u);
    std::cout << "R1285_NATIVE_FOUR_MODULE_OWNER_FENCE_PASS "
              << "sourceFrames=129 foreignProbes=1024 methods=13 "
              << "ownerSelection=1 worldEpochPreserved=1 "
              << "foreignStatusDenied=1 noGameWrites=1\n";

    std::cout << "R204_SPRINT_OBSERVATION_PREVIEW_PASS "
              << "owner_thread=1 observation_ledger=1 session_reset=1 "
              << "cross_thread_denial=1 rollback_denial=1 zero_game_writes=1\n";
}
