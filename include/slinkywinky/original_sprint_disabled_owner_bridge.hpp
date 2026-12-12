#pragma once
// R467: the existing R211 native Sprint module owner consumes the accepted
// original-game Sprint source receipt, but remains explicitly DISABLED.
// No GUI authority, game input, movement, packet or Sprint mutation is
// claimed here. Unknown source fields never enable a policy callback.
#include "slinkywinky/original_sprint_source_receipt.hpp"
#include "slinkywinky/sprint_observation_preview.hpp"
#include <cstdint>
#include <optional>
#include <thread>

namespace slinkywinky {
struct OriginalSprintDisabledOwnerState {
    std::uint64_t source_tick=0;
    std::uint64_t generation=0;
    bool world_ready=false;
    bool sprint_known=false;
    bool observed_sprinting=false;
    bool requested_enabled=false;
    bool active_in_world=false;
    // R468: -1 is UNKNOWN, not permission for gameplay or GUI input.
    int original_gui_state=-1;
};
class OriginalSprintDisabledOwnerBridge final {
public:
    OriginalSprintDisabledOwnerBridge() : owner_thread_(std::this_thread::get_id()) {
        // SprintObservationPreview historically defaults Sprint selection ON.
        // Never allow construction of this original-game source consumer to
        // activate a reconstructed module without a separate GUI authority.
        ready_=native_owner_.request_module({"Sprint",false});
        const auto state=native_owner_.control_state("Sprint");
        ready_=ready_ && state.has_value() &&
               !state->requested_enabled && !state->active_in_world;
    }
    OriginalSprintDisabledOwnerBridge(const OriginalSprintDisabledOwnerBridge&)=delete;
    OriginalSprintDisabledOwnerBridge& operator=(const OriginalSprintDisabledOwnerBridge&)=delete;

    bool observe(const ObservationFrame& source,
                 const OriginalSprintSourceReceipt& receipt,
                 int gui_screen_state=-1) noexcept {
        if(retired_ || !ready_ || std::this_thread::get_id()!=owner_thread_)
            return false;
        const bool present=(source.flags&3u)==3u;
        if(gui_screen_state<-1 || gui_screen_state>1 ||
           receipt.source_tick==0 || receipt.world_generation==0 ||
           receipt.world_generation!=source.generation ||
           receipt.world_ready!=present || source.generation==0 ||
           (source.flags&~7u)!=0 ||
           ((source.flags&2u)!=0 && (source.flags&1u)==0) ||
           ((source.flags&4u)!=0 && (source.flags&3u)!=3u) ||
           (receipt.sprint_known&&!present) ||
           (receipt.observed_sprinting&&!receipt.sprint_known) ||
           (last_ && (receipt.source_tick!=last_->source_tick+1u ||
                      receipt.world_generation<last_->generation)) ||
           (!last_ && receipt.source_tick!=1u)) {
            retire();
            return false;
        }
        try {
            reference_compat::SprintObservedTick input{};
            input.observation=source;
            input.update.player_present=present;
            input.update.player_sprinting=
                receipt.sprint_known && receipt.observed_sprinting;
            // Pure original source state. The manager remains DISABLED:
            // this must never become input capture or a policy action.
            input.update.gui_open=gui_screen_state==1;
            input.movement.player_present=present;
            // Current source does not authenticate GUI focus, movement
            // input, item-use phase or Sprint hotkey. These remain default
            // placeholders ONLY while Sprint is disabled: if selection
            // were ever changed, this adapter fails closed below.
            const auto before=native_owner_.control_state("Sprint");
            if(!before || before->requested_enabled ||
               before->active_in_world) {
                retire();
                return false;
            }
            const auto evaluated=native_owner_.observe(input);
            const auto after=native_owner_.control_state("Sprint");
            if(!evaluated.admitted || evaluated.accepted_ticks!=receipt.source_tick ||
               evaluated.generation!=receipt.world_generation ||
               evaluated.world_ready!=present ||
               !after || after->requested_enabled || after->active_in_world ||
               after->world_generation!=receipt.world_generation ||
               evaluated.update.proposed_key_pressed ||
               evaluated.update.proposed_player_sprinting.has_value() ||
               evaluated.movement.proposed_speed.has_value() ||
               evaluated.movement.propose_set_sprinting ||
               evaluated.proposed_jump_ticks.has_value() ||
               evaluated.no_slow.has_value() ||
               evaluated.anti_debuff.has_value()) {
                retire();
                return false;
            }
            last_=OriginalSprintDisabledOwnerState{
                receipt.source_tick,receipt.world_generation,present,
                receipt.sprint_known,receipt.observed_sprinting,false,false,
                gui_screen_state
            };
            return true;
        }catch(...) {
            retire();
            return false;
        }
    }
    std::optional<OriginalSprintDisabledOwnerState> snapshot() const noexcept {
        if(retired_ || std::this_thread::get_id()!=owner_thread_)
            return std::nullopt;
        return last_;
    }
    // R517: this is the REAL original game-thread/native Sprint owner
    // reviewing a verified control REQUEST, not an activation ACK.
    // The R467 adapter has no authenticated movement/key/item-use
    // observation, so enabling Sprint is explicitly denied. A preview
    // click can never provide these missing original-game inputs.
    bool deny_unverified_sprint_enable(
            std::uint64_t observed_tick,std::uint64_t generation) noexcept {
        if(retired_ || !ready_ ||
           std::this_thread::get_id()!=owner_thread_ ||
           !last_ || observed_tick==0 || generation==0 ||
           observed_tick!=last_->source_tick ||
           generation!=last_->generation ||
           !last_->world_ready || last_->original_gui_state!=1 ||
           last_->requested_enabled || last_->active_in_world)
            return false;
        const auto actual=native_owner_.control_state("Sprint");
        return actual && !actual->requested_enabled &&
               !actual->active_in_world &&
               actual->world_generation==generation;
    }

    bool retire() noexcept {
        if(retired_ || std::this_thread::get_id()!=owner_thread_)
            return false;
        last_.reset();
        retired_=true;
        return native_owner_.shutdown() || native_owner_.stopped();
    }
private:
    const std::thread::id owner_thread_;
    reference_compat::SprintObservationPreview native_owner_{};
    std::optional<OriginalSprintDisabledOwnerState> last_{};
    bool ready_=false;
    bool retired_=false;
};
} // namespace slinkywinky
