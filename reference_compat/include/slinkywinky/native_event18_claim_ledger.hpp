#pragma once
// R438: first-party C++ one-shot Event18 claim, tied to the R434 phase
// receipt. CI/test-only. Not an original Slinky event authentication key.
#include "slinkywinky/candidate_world_tick_sequence.hpp"
#include <cstdint>
namespace slinkywinky::reference_compat {
class NativeEvent18ClaimLedger final {
public:
    bool claim(std::uint64_t generation, std::uint64_t tick,
               const CandidateWorldTickSequence::Receipt& receipt,
               bool owner_idle, bool live_world) noexcept {
        if(retired_ || !live_world || !owner_idle || generation==0 || tick==0 ||
           receipt.world_generation!=generation || receipt.tick!=tick ||
           receipt.event16!=1 || receipt.event17!=1 ||
           receipt.event18!=1 || receipt.event13!=0 ||
           !receipt.world_update_completed ||
           !receipt.event13_skipped_by_gate ||
           (generation==claimed_generation_ && tick<=claimed_tick_) ||
           (claimed_generation_!=0 && generation<claimed_generation_))
            return false;
        claimed_generation_=generation;
        claimed_tick_=tick; // irrevocable before Java field actions
        return true;
    }
    void retire() noexcept {retired_=true;}
    bool is_retired() const noexcept {return retired_;}
    std::uint64_t last_claimed_tick() const noexcept {return claimed_tick_;}
private:
    std::uint64_t claimed_generation_=0, claimed_tick_=0;
    bool retired_=false;
};
}
