#pragma once
// R1270: exact-source-owned admission into the EXISTING first-party R211
// C++ native module manager. No invented second policy engine, no JVM
// pointers, OS keyboard events, packet mutations or game field writes.
#include "slinkywinky/sprint_observation_preview.hpp"
#include <cstdint>
#include <cmath>
#include <limits>
#include <optional>
#include <thread>

namespace slinkywinky {
struct OriginalTwoModuleReceipt final {
    std::uint64_t source_tick=0,world_generation=0;
    unsigned requested_mask=0,active_mask=0,proposal_mask=0;
};
class OriginalTwoModuleOwnerGate final {
public:
    OriginalTwoModuleOwnerGate() : owner_(std::this_thread::get_id()) {
        // R211's old preview defaults Sprint ON. Explicitly turn it OFF,
        // along with Jump, before any source tick can become authoritative.
        ready_=native_.request_module({"Sprint",false}) &&
               native_.request_module({"No Jump Delay",false});
        const auto j=native_.control_state("No Jump Delay");
        const auto s=native_.control_state("Sprint");
        ready_=ready_ && j && s && !j->requested_enabled &&
               !s->requested_enabled && !j->active_in_world &&
               !s->active_in_world;
        if(!ready_)native_.shutdown();
    }
    OriginalTwoModuleOwnerGate(const OriginalTwoModuleOwnerGate&)=delete;
    OriginalTwoModuleOwnerGate& operator=(const OriginalTwoModuleOwnerGate&)=delete;
    bool on_owner_thread()const noexcept{
        return std::this_thread::get_id()==owner_;
    }
    // The source manager is owner-thread confined, including its state
    // queries. Reading ready_/retired_ on a foreign thread races with an
    // owner tick/shutdown and is not an observational capability.
    bool ready()const noexcept{
        return on_owner_thread() && ready_ && !retired_;
    }
    bool retired()const noexcept{
        return on_owner_thread() && retired_;
    }
    std::optional<OriginalTwoModuleReceipt> tick(
        std::uint64_t source_tick,unsigned requested_mask,
        int jump_ticks,float forward,bool using_item,bool sprinting) noexcept {
        // Reject foreign JNI callers BEFORE reading any mutable owner
        // state, even in a failure path that later attempts retirement.
        if(!on_owner_thread() || !ready() ||
           source_tick==0 || source_tick>36000 ||
           source_tick!=last_tick_+1 || requested_mask>3u ||
           jump_ticks<0 || jump_ticks>10 ||
           !std::isfinite(forward) || forward<-1.0f || forward>1.0f) {
            retire_on_owner();
            return std::nullopt;
        }
        try {
            const bool jump=(requested_mask&1u)!=0;
            const bool sprint=(requested_mask&2u)!=0;
            if(!native_.request_module({"No Jump Delay",jump}) ||
               !native_.request_module({"Sprint",sprint})) {
                retire_on_owner();return std::nullopt;
            }
            reference_compat::SprintObservedTick input{};
            // Exact source owner supplies one real game callback per call.
            // Logical elapsed time is tick-relative, NOT wall-clock or
            // an independently authenticated commercial event dispatcher.
            input.observation.time_ms=source_tick*50u;
            input.observation.generation=1u; // source lease retires on world drift
            input.observation.flags=3u; // pinned original world + player
            input.update.player_present=true;
            input.update.gui_open=false;
            input.update.player_sprinting=sprinting;
            input.movement.player_present=true;
            input.movement.forward=forward;
            input.movement.using_item=using_item;
            if(jump)
                input.jump_delay=reference_compat::JumpDelayInput{true,jump_ticks};
            const auto admitted=native_.observe(input);
            if(!admitted.admitted || !admitted.world_ready ||
               admitted.generation!=1u ||
               admitted.accepted_ticks!=source_tick) {
                retire_on_owner();return std::nullopt;
            }
            const auto j=native_.control_state("No Jump Delay");
            const auto s=native_.control_state("Sprint");
            if(!j || !s || j->requested_enabled!=jump ||
               s->requested_enabled!=sprint ||
               j->active_in_world!=jump ||
               s->active_in_world!=sprint ||
               j->world_generation!=1u || s->world_generation!=1u ||
               (jump && (!admitted.proposed_jump_ticks ||
                         *admitted.proposed_jump_ticks!=0)) ||
               (sprint && !admitted.update.proposed_key_pressed)) {
                retire_on_owner();return std::nullopt;
            }
            last_tick_=source_tick;
            const unsigned proposals=
                (jump?1u:0u)|(sprint?2u:0u);
            return OriginalTwoModuleReceipt{
                source_tick,1u,requested_mask,
                static_cast<unsigned>((j->active_in_world?1u:0u)|
                                      (s->active_in_world?2u:0u)),
                proposals};
        }catch(...) {
            retire_on_owner();return std::nullopt;
        }
    }
    bool retire_on_owner() noexcept {
        if(std::this_thread::get_id()!=owner_ || retired_)return false;
        retired_=true;
        return native_.shutdown();
    }
private:
    const std::thread::id owner_;
    reference_compat::SprintObservationPreview native_{};
    std::uint64_t last_tick_=0;
    bool ready_=false,retired_=false;
};
} // namespace slinkywinky
