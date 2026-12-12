#pragma once
// R466: primitive-only game-thread source receipt for the ORIGINAL observed
// Sprint state. This is NOT a native Sprint module activation or a gameplay
// permission. No JVM objects, game pointers, buttons or packets are retained.
#include "slinkywinky/observation.hpp"
#include <cstdint>
#include <optional>
#include <thread>
#include <limits>

namespace slinkywinky {
struct OriginalSprintSourceReceipt {
    std::uint64_t source_tick=0;   // exact committed native observation count
    std::uint64_t world_generation=0;
    bool world_ready=false;
    bool sprint_known=false;
    bool observed_sprinting=false;
};
class OriginalSprintSourceLedger final {
public:
    OriginalSprintSourceLedger() : owner_(std::this_thread::get_id()) {}
    OriginalSprintSourceLedger(const OriginalSprintSourceLedger&)=delete;
    OriginalSprintSourceLedger& operator=(const OriginalSprintSourceLedger&)=delete;
    // Called only AFTER ObservationLedger committed a zero-action native
    // frame. The passed snapshot is the authoritative *current* JNI owner
    // observation, not an external UI/selector's asserted generation.
    bool record(const ObservationStatus& accepted,
                bool sprint_known,bool sprinting) noexcept {
        if(revoked_ || owner_!=std::this_thread::get_id() ||
           accepted.valid_ticks==0 || accepted.generation==0 ||
           (accepted.flags&~7u)!=0 ||
           ((accepted.flags&2u)!=0 && (accepted.flags&1u)==0) ||
           ((accepted.flags&4u)!=0 && (accepted.flags&3u)!=3u))
            return false;
        const bool world_ready=(accepted.flags&3u)==3u;
        // An unknown sprint bit is never an authoritative "not sprinting".
        // A genuine sprint observation requires a live world and player.
        if((sprint_known&&!world_ready) || (sprinting&&!sprint_known))
            return false;
        if(last_) {
            if(last_->source_tick==std::numeric_limits<std::uint64_t>::max() ||
               accepted.valid_ticks!=last_->source_tick+1u ||
               accepted.generation<last_->world_generation)
                return false;
        }else if(accepted.valid_ticks!=1u) {
            // Cannot attach midstream or claim a source tick that lacks a
            // fresh admission in this native observation session.
            return false;
        }
        last_=OriginalSprintSourceReceipt{
            accepted.valid_ticks,accepted.generation,world_ready,
            sprint_known,sprinting
        };
        return true;
    }
    std::optional<OriginalSprintSourceReceipt> snapshot() const noexcept {
        if(revoked_ || owner_!=std::this_thread::get_id())return std::nullopt;
        return last_;
    }
    bool revoke() noexcept {
        if(revoked_ || owner_!=std::this_thread::get_id())return false;
        last_.reset();
        revoked_=true;
        return true;
    }
private:
    const std::thread::id owner_;
    std::optional<OriginalSprintSourceReceipt> last_{};
    bool revoked_=false;
};
} // namespace slinkywinky
