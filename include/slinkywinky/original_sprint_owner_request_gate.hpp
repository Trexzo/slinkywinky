#pragma once
// R517: a verified original-client native mouse INTENT can propose an
// ENABLE request to the actual original Sprint owner. Until the source
// authenticates movement, input and item-use state, the owner explicitly
// DENIES the request, never acknowledges or activates Sprint.
#include "slinkywinky/original_sprint_painted_input_lease.hpp"
#include "slinkywinky/original_sprint_disabled_owner_bridge.hpp"
#include <cstdint>
#include <limits>
#include <optional>
#include <thread>

namespace slinkywinky {
enum class OriginalSprintRequestPhase : unsigned char {
    Idle, Pending, Denied
};
struct OriginalSprintRequestReview final {
    std::uint64_t request_id=0,candidate_id=0,source_tick=0;
    std::uint64_t world_generation=0;
    int catalog_index=25;
    bool enable=true;
    bool dispatched_to_live_controller=false;
    bool acknowledged=false;
    bool active_in_world=false;
    // Explicit, source-checked refusal: live movement/key inputs absent.
    bool denied_missing_authenticated_inputs=true;
};
class OriginalSprintOwnerRequestGate final {
public:
    OriginalSprintOwnerRequestGate() noexcept:
        owner_(std::this_thread::get_id()) {}
    OriginalSprintOwnerRequestGate(const OriginalSprintOwnerRequestGate&)=delete;
    OriginalSprintOwnerRequestGate& operator=(const OriginalSprintOwnerRequestGate&)=delete;
    bool offer(const OriginalSprintInputIntent& intent,
               const OriginalSprintDisabledOwnerState& actual) noexcept {
        if(std::this_thread::get_id()!=owner_ ||
           pending_ || last_.has_value() ||
           phase_!=OriginalSprintRequestPhase::Idle ||
           next_id_==0 ||
           next_id_==std::numeric_limits<std::uint64_t>::max() ||
           intent.candidate_id==0 || intent.catalog_index!=25 ||
           intent.native_module_request || intent.native_module_ack ||
           intent.observed_tick==0 ||
           intent.painted_tick==0 ||
           intent.observed_tick!=intent.painted_tick+1u ||
           intent.world_generation==0 ||
           intent.frame_sequence==0 ||
           actual.source_tick!=intent.observed_tick ||
           actual.generation!=intent.world_generation ||
           !actual.world_ready || actual.original_gui_state!=1 ||
           actual.requested_enabled || actual.active_in_world)
            return false;
        pending_=intent;
        phase_=OriginalSprintRequestPhase::Pending;
        return true;
    }
    // Invoked only by the actual game-thread module owner AFTER R516
    // source painting/mouse intent. Claiming a request is not an ACK.
    std::optional<OriginalSprintRequestReview> review_on_real_owner(
            OriginalSprintDisabledOwnerBridge& native_owner,
            std::uint64_t candidate_id,
            const OriginalSprintDisabledOwnerState& actual) noexcept {
        if(std::this_thread::get_id()!=owner_ ||
           !pending_ || phase_!=OriginalSprintRequestPhase::Pending ||
           candidate_id!=pending_->candidate_id ||
           candidate_id==0 ||
           actual.source_tick!=pending_->observed_tick ||
           actual.generation!=pending_->world_generation ||
           actual.requested_enabled || actual.active_in_world ||
           !native_owner.deny_unverified_sprint_enable(
               actual.source_tick,actual.generation)) {
            // Any attempted review retires the pending request without
            // leaving an activation-capable state on this session.
            if(std::this_thread::get_id()==owner_) {
                pending_.reset();
                phase_=OriginalSprintRequestPhase::Denied;
            }
            return std::nullopt;
        }
        const OriginalSprintRequestReview review{
            next_id_++,pending_->candidate_id,pending_->observed_tick,
            pending_->world_generation,25,true,false,false,false,true
        };
        pending_.reset();
        phase_=OriginalSprintRequestPhase::Denied;
        last_=review;
        return review;
    }
    OriginalSprintRequestPhase phase() const noexcept {
        return std::this_thread::get_id()==owner_?
            phase_:OriginalSprintRequestPhase::Denied;
    }
    std::optional<OriginalSprintRequestReview> last_denial() const noexcept {
        if(std::this_thread::get_id()!=owner_)return std::nullopt;
        return last_;
    }
    void retire() noexcept {
        if(std::this_thread::get_id()!=owner_)return;
        pending_.reset();
        phase_=OriginalSprintRequestPhase::Denied;
    }
private:
    const std::thread::id owner_;
    std::optional<OriginalSprintInputIntent> pending_;
    std::optional<OriginalSprintRequestReview> last_;
    OriginalSprintRequestPhase phase_=OriginalSprintRequestPhase::Idle;
    std::uint64_t next_id_=1;
};
} // namespace slinkywinky
