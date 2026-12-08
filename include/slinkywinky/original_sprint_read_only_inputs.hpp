#pragma once
// R521: same REAL original game/native Sprint owner coordinates a READ ONLY
// input sample asserted by the source-admitted original Java owner tick.
// This is NOT independent native validation of JVM field values, keyboard
// ownership, a module enable request, activation or acknowledgement.
#include "slinkywinky/original_sprint_disabled_owner_bridge.hpp"
#include <cmath>
#include <cstdint>
#include <optional>
#include <thread>

namespace slinkywinky {
struct OriginalSprintReadOnlyInputs final {
    std::uint64_t source_tick=0, world_generation=0;
    float forward=0.0f,strafe=0.0f;
    bool sprint_key_pressed=false,using_item=false;
    bool movement_known=true,sprint_key_known=true,item_use_known=true;
    bool physical_input_owned=false,gameplay_permission=false;
    bool module_activated=false;
};

class OriginalSprintReadOnlyInputLedger final {
public:
    OriginalSprintReadOnlyInputLedger() noexcept :
        owner_(std::this_thread::get_id()) {}
    OriginalSprintReadOnlyInputLedger(
        const OriginalSprintReadOnlyInputLedger&)=delete;
    OriginalSprintReadOnlyInputLedger& operator=(
        const OriginalSprintReadOnlyInputLedger&)=delete;

    // Java source asserts these primitive values only AFTER its three exact
    // original world/player checks; C++ independently validates the native
    // source coordinates, current disabled owner and value domain.
    bool record(const OriginalSprintDisabledOwnerState& actual,
                std::uint64_t source_tick,std::uint64_t generation,
                float forward,float strafe,bool key_pressed,
                bool using_item) noexcept {
        if(retired_ || std::this_thread::get_id()!=owner_ ||
           source_tick==0 || generation==0 ||
           actual.source_tick!=source_tick ||
           actual.generation!=generation ||
           !actual.world_ready || actual.original_gui_state!=1 ||
           !actual.sprint_known ||
           actual.requested_enabled || actual.active_in_world ||
           !std::isfinite(forward) || !std::isfinite(strafe) ||
           forward < -1.0f || forward > 1.0f ||
           strafe < -1.0f || strafe > 1.0f ||
           (last_ && (last_->source_tick==UINT64_MAX ||
             source_tick!=last_->source_tick+1u ||
             generation<last_->world_generation)))
            return false;
        // A sample may be attached only after the actual source frame
        // advanced. The first accepted frame must be tick 1. Repeated,
        // out-of-order, foreign-thread or skipped frames never mutate it.
        if(!last_ && source_tick!=1u)return false;
        last_=OriginalSprintReadOnlyInputs{
            source_tick,generation,forward,strafe,key_pressed,using_item,
            true,true,true,false,false,false
        };
        return true;
    }
    std::optional<OriginalSprintReadOnlyInputs> snapshot(
            const OriginalSprintDisabledOwnerState& current) const noexcept {
        if(retired_ || std::this_thread::get_id()!=owner_ ||
           !last_ || last_->source_tick!=current.source_tick ||
           last_->world_generation!=current.generation ||
           !current.world_ready || current.original_gui_state!=1 ||
           current.requested_enabled || current.active_in_world)
            return std::nullopt;
        return last_;
    }
    void revoke() noexcept {
        if(std::this_thread::get_id()!=owner_)return;
        last_.reset();
        retired_=true;
    }
private:
    const std::thread::id owner_;
    std::optional<OriginalSprintReadOnlyInputs> last_{};
    bool retired_=false;
};
} // namespace slinkywinky
