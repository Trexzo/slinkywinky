#pragma once
// R434: isolated, owner-thread world-update event sequencing from the exact
// candidate's R431/R433 native ordering. No original DLL, JNI, hooking,
// Minecraft API or gameplay side effects. Caller-supplied callbacks MUST
// be separately admitted before integrating into any real runtime.
#include <cstdint>
#include <thread>
#include <utility>
namespace slinkywinky::reference_compat {
class CandidateWorldTickSequence final {
public:
    enum class Phase : unsigned char {
        Idle, Await16, Await17, AwaitWorldUpdate, ExecutingWorldUpdate,
        Await18, AwaitRotationGate, Dispatching, ReadyToFinish, Aborted
    };
    struct Receipt {
        std::uint64_t world_generation=0;
        std::uint64_t tick=0;
        unsigned event16=0, event17=0, event18=0, event13=0;
        bool world_update_completed=false;
        bool event13_skipped_by_gate=false;
    };
    CandidateWorldTickSequence() noexcept : owner_(std::this_thread::get_id()) {}
    CandidateWorldTickSequence(const CandidateWorldTickSequence&)=delete;
    CandidateWorldTickSequence& operator=(const CandidateWorldTickSequence&)=delete;
    bool attach_world(std::uint64_t generation) noexcept {
        if(!is_owner() || active_generation_ || !generation ||
           generation<=highest_generation_ || phase_!=Phase::Idle)return false;
        active_generation_=generation;
        highest_generation_=generation;
        last_tick_=0;
        last_receipt_={};
        return true;
    }
    bool begin_tick(std::uint64_t generation,std::uint64_t tick) noexcept {
        if(!is_owner() || phase_!=Phase::Idle || !active_generation_ ||
           generation!=active_generation_ || !tick || tick<=last_tick_)
            return false;
        last_tick_=tick; // even aborted ticks cannot be replayed
        current_=Receipt{};
        current_.world_generation=generation;
        current_.tick=tick;
        phase_=Phase::Await16;
        return true;
    }
    template<class Dispatch> bool event16(Dispatch&& dispatch) {
        return deliver(16u,Phase::Await16,Phase::Await17,
                       std::forward<Dispatch>(dispatch),current_.event16);
    }
    template<class Dispatch> bool event17(Dispatch&& dispatch) {
        return deliver(17u,Phase::Await17,Phase::AwaitWorldUpdate,
                       std::forward<Dispatch>(dispatch),current_.event17);
    }
    // R436: preserve the *real* WorldClient.updateEntities() call boundary.
    // These are two separate calls on the SAME owner thread; a callback
    // must not claim world-update completion until after Minecraft returns.
    bool begin_world_update() noexcept {
        if(!admit(Phase::AwaitWorldUpdate))return false;
        phase_=Phase::ExecutingWorldUpdate;
        return true;
    }
    bool complete_world_update() noexcept {
        if(!admit(Phase::ExecutingWorldUpdate))return false;
        current_.world_update_completed=true;
        phase_=Phase::Await18;
        return true;
    }
    // Existing offline synchronous helper retains its tested behavior.
    template<class Work> bool run_world_update(Work&& work) {
        if(!begin_world_update())return false;
        try {std::forward<Work>(work)();}
        catch(...) {phase_=Phase::Aborted;throw;}
        return complete_world_update();
    }
    template<class Dispatch> bool event18(Dispatch&& dispatch) {
        return deliver(18u,Phase::Await18,Phase::AwaitRotationGate,
                       std::forward<Dispatch>(dispatch),current_.event18);
    }
    // Candidate nonzero is_event_handled(13) skips event13 dispatch.
    template<class Dispatch> bool rotation_gate(bool event13_already_handled,
                                                 Dispatch&& dispatch) {
        if(!admit(Phase::AwaitRotationGate))return false;
        if(event13_already_handled) {
            current_.event13_skipped_by_gate=true;
            phase_=Phase::ReadyToFinish;
            return true;
        }
        return deliver(13u,Phase::AwaitRotationGate,Phase::ReadyToFinish,
                       std::forward<Dispatch>(dispatch),current_.event13);
    }
    bool finish_tick() noexcept {
        if(!admit(Phase::ReadyToFinish))return false;
        if(current_.event16!=1 || current_.event17!=1 ||
           current_.event18!=1 || !current_.world_update_completed ||
           current_.event13>1 ||
           (current_.event13_skipped_by_gate != (current_.event13==0))) {
            phase_=Phase::Aborted;
            return false;
        }
        last_receipt_=current_;
        phase_=Phase::Idle;
        return true;
    }
    bool abort_tick() noexcept {
        if(!is_owner() || phase_==Phase::Idle)return false;
        current_={};
        phase_=Phase::Idle;
        return true;
    }
    bool lose_world() noexcept {
        if(!is_owner() || !active_generation_)return false;
        active_generation_=0;
        phase_=Phase::Idle;
        current_={};
        last_receipt_={};
        return true;
    }
    bool is_owner() const noexcept {
        return std::this_thread::get_id()==owner_;
    }
    Phase phase() const noexcept {return phase_;}
    std::uint64_t generation() const noexcept {return active_generation_;}
    const Receipt& last_receipt() const noexcept {return last_receipt_;}
private:
    bool admit(Phase expected) noexcept {
        if(!is_owner())return false;
        if(phase_!=expected) {
            if(phase_!=Phase::Idle && phase_!=Phase::Aborted)
                phase_=Phase::Aborted;
            return false;
        }
        return active_generation_!=0;
    }
    template<class Dispatch> bool deliver(unsigned event,Phase expected,
                                           Phase next,Dispatch&& dispatch,
                                           unsigned& count) {
        if(!admit(expected))return false;
        phase_=Phase::Dispatching; // prevents reentrant phase advancement
        bool ok=false;
        try {ok=static_cast<bool>(std::forward<Dispatch>(dispatch)(event));}
        catch(...) {phase_=Phase::Aborted;throw;}
        if(phase_!=Phase::Dispatching)return false;
        if(!ok){phase_=Phase::Aborted;return false;}
        ++count;
        phase_=next;
        return true;
    }
    const std::thread::id owner_;
    std::uint64_t active_generation_=0;
    std::uint64_t highest_generation_=0;
    std::uint64_t last_tick_=0;
    Phase phase_=Phase::Idle;
    Receipt current_{};
    Receipt last_receipt_{};
};
} // namespace slinkywinky::reference_compat
