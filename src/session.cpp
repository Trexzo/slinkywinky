#include "slinkywinky/session.hpp"
#include <atomic>
#include <limits>

namespace slinkywinky {
namespace {
// Out-of-band release_all is never submitted through RuntimeMailbox, so
// its normal per-mailbox command sequence cannot distinguish two hosts.
// Assign a monotonic process-local receipt identity at the EXISTING session
// owner. This is a correctness version, not an unguessable authorization
// token. Saturate rather than wrapping into a reusable ID.
std::uint64_t next_release_receipt() noexcept {
    static std::atomic<std::uint64_t> next{1u};
    auto current=next.load(std::memory_order_relaxed);
    while(current!=0u &&
          current!=std::numeric_limits<std::uint64_t>::max()) {
        if(next.compare_exchange_weak(current,current+1u,
                                      std::memory_order_relaxed))
            return current;
    }
    return 0u; // exhausted: no acknowledgement can rearm this session
}
bool same_release(const Command& a,const Command& b) noexcept {
    return a.kind==CommandKind::release_all &&
           b.kind==CommandKind::release_all &&
           a.generation==b.generation && a.sequence!=0u &&
           a.sequence==b.sequence &&
           a.first==0.f && a.second==0.f &&
           b.first==0.f && b.second==0.f;
}
}

HostSession::HostSession(std::array<std::uint32_t,4> seed) : coordinator_(seed) {}
bool HostSession::admitted_running_world() const {
    // The mailbox itself is a low-level public compatibility interface.
    // Its raw phase/epoch cannot authorize a HostSession world implicitly.
    return admitted_world_generation_!=0u &&
           mailbox_.on_owner_thread() &&
           mailbox_.phase()==RuntimePhase::running &&
           mailbox_.generation()==admitted_world_generation_;
}
bool HostSession::attach() {
    // A caller that stopped the raw mailbox without HostSession::shutdown
    // has NOT supplied a release receipt for the active host world. Never
    // let that unverified lifecycle loss silently rearm the same session.
    if(admitted_world_generation_!=0u || pending_release_ ||
       !mailbox_.attach_owner())return false;
    // A fresh attach can never resurrect a prior profile or packet epoch.
    held_.discard_all();
    coordinator_.reset_world();
    configured_=false;
    configured_document_.clear();
    pending_release_.reset();
    admitted_world_generation_=0;
    have_last_tick_=false;
    last_elapsed_ms_=0;
    return true;
}
bool HostSession::start_world() {
    // A transition to Attached is NOT proof that the old synthetic
    // controls were released by the receiving standalone host.
    if(!mailbox_.on_owner_thread() || pending_release_ ||
       admitted_world_generation_!=0u ||
       !mailbox_.begin_world())return false;
    admitted_world_generation_=mailbox_.generation();
    have_last_tick_=false;
    last_elapsed_ms_=0;
    return admitted_world_generation_!=0u;
}
bool HostSession::acknowledge_release_applied(
        const Command& applied_release) {
    // Source receipt only: only the owner can attest a release. Neither
    // this API nor the host model can observe a physical OS/game action.
    if(!mailbox_.on_owner_thread() ||
       mailbox_.phase()!=RuntimePhase::attached ||
       !pending_release_ ||
       !same_release(applied_release,*pending_release_))
        return false;
    const auto now=mailbox_.generation();
    if(now<=pending_release_->generation ||
       now-pending_release_->generation!=1u)return false;
    pending_release_.reset();
    return true;
}
bool HostSession::retire_generation(const Command& release) {
    // Centralize world rotation + exclusive receipt identity for both
    // profile changes and fail-closed world retirement. Never recycle
    // another session's same-generation release acknowledgement.
    if(pending_release_ || !admitted_running_world() ||
       release.kind!=CommandKind::release_all ||
       release.generation!=admitted_world_generation_ ||
       !mailbox_.world_changed())
        return false;
    pending_release_=release;
    admitted_world_generation_=0;
    have_last_tick_=false;
    last_elapsed_ms_=0;
    return true;
}
std::optional<HostBatch> HostSession::configure(
        const ClientSettings& next,bool physical_left,bool physical_right) {
    // All profile validation, commit and epoch changes occur on the SAME
    // host owner thread. The UI only supplies a value-copied snapshot.
    if(!mailbox_.on_owner_thread() || pending_release_)
        return std::nullopt;
    const auto phase=mailbox_.phase();
    if(phase!=RuntimePhase::attached && phase!=RuntimePhase::running)
        return std::nullopt;
    // The caller can still access the low-level mailbox for legacy
    // experiments. A raw phase change must not establish a profile
    // transaction in a world this HostSession never started/retired.
    if((phase==RuntimePhase::running && !admitted_running_world()) ||
       (phase==RuntimePhase::attached && admitted_world_generation_!=0u))
        return std::nullopt;
    auto document=serialize_settings(next);
    const auto checked=parse_settings(document);
    if(!checked.valid)return std::nullopt;
    HostBatch batch;
    batch.valid=true;
    if(configured_ && configured_document_==document)
        return batch; // idempotent: no spurious generation or input release
    if(phase==RuntimePhase::running) {
        // Never allow pre-profile queued actions to cross into a changed
        // profile, even when the Minecraft world itself did not change.
        batch=release_state(physical_left,physical_right);
        if(!retire_generation(batch.commands.front()))
            return std::nullopt;
    }
    held_.discard_all();
    configured_settings_=checked.settings;
    // swap is noexcept after all validation/allocations have completed.
    configured_document_.swap(document);
    configured_=true;
    return batch;
}
HostBatch HostSession::tick(TickSnapshot observation) {
    if(!mailbox_.on_owner_thread() || !configured_)return {};
    return tick_impl(observation,configured_settings_);
}
HostBatch HostSession::tick(TickSnapshot observation,
                            const ClientSettings& settings) {
    // No second settings authority after the canonical value-copy has
    // been installed. Legacy callers remain supported when unconfigured.
    if(!mailbox_.on_owner_thread() || configured_)return {};
    return tick_impl(observation,settings);
}
bool HostSession::queue_packet_notice(std::uint32_t id,std::uint64_t received_ms) {
    return queue_packet_notice_for_generation(
        mailbox_.generation(),id,received_ms);
}
bool HostSession::queue_packet_notice_for_generation(
        std::uint64_t source_generation,std::uint32_t id,
        std::uint64_t received_ms) {
    if(source_generation==0u || !mailbox_.on_owner_thread() ||
       pending_release_ || !admitted_running_world() ||
       source_generation!=admitted_world_generation_)return false;
    return held_.enqueue(id,received_ms,source_generation);
}
HostBatch HostSession::tick_impl(TickSnapshot snapshot,const ClientSettings& settings) {
    HostBatch batch;
    // Also fence the configured/legacy tick if an external user of the
    // low-level mailbox starts a new epoch without the HostSession receipt.
    if(!mailbox_.on_owner_thread() || pending_release_ ||
       !admitted_running_world())return batch;
    const auto gen=mailbox_.generation();
    if(snapshot.generation!=gen || !snapshot.world_valid ||
       (have_last_tick_ && snapshot.elapsed_ms<last_elapsed_ms_)) {
        // Missing/stale world or a rewound source clock invalidates BOTH the
        // pending command epoch and packet-release timestamps. No command
        // from the rejected tick may cross a world generation boundary.
        return retire_world(snapshot.mouse_left,snapshot.mouse_right,false);
    }
    batch.decision=coordinator_.tick(snapshot,settings.combat);
    auto submit=[&](CommandKind k,float a=0,float b=0){
        if (!mailbox_.submit_for_generation(gen,k,a,b))
            batch.emergency_release=true;
    };
    if(batch.decision.rotation)
        submit(CommandKind::set_rotation,batch.decision.rotation->yaw,batch.decision.rotation->pitch);
    if(batch.decision.left_edge!=KeyEdge::none)
        submit(CommandKind::set_attack,batch.decision.left_held?1.f:0.f);
    if(batch.decision.right_edge!=KeyEdge::none)
        submit(CommandKind::set_block,batch.decision.right_held?1.f:0.f);
    if(batch.decision.attempt_attack) submit(CommandKind::attack_pulse);
    batch.commands=mailbox_.drain();
    if(batch.emergency_release || mailbox_.overflowed()) {
        // A valid source producer may have lost a command on a full
        // mailbox even if this idle tick emitted NO command of its own.
        // Never apply a partial queue with a potentially missing key-up.
        // Discard already-drained actions and retire the entire generation:
        // continuing the same world after an emergency release could replay
        // late producer submissions on the next tick.
        return retire_world(snapshot.mouse_left,snapshot.mouse_right,false);
    }
    if(settings.backtrack_enabled) {
        batch.released_packet_notices=held_.expire(snapshot.elapsed_ms,settings.backtrack_ms,gen);
    } else {
        batch.released_packet_notices=held_.release_all(gen);
    }
    batch.valid=true;
    have_last_tick_=true;
    last_elapsed_ms_=snapshot.elapsed_ms;
    return batch;
}
HostBatch HostSession::retire_world(bool left,bool right,bool explicit_leave) {
    auto batch=release_state(left,right);
    held_.discard_all();
    have_last_tick_=false;
    last_elapsed_ms_=0;
    const bool rotated=retire_generation(batch.commands.front());
    // Never return a release for an unverified lifecycle transition.
    if(!rotated)batch.commands.clear();
    batch.valid=rotated && explicit_leave;
    return batch;
}
HostBatch HostSession::release_state(bool left,bool right) {
    HostBatch batch;
    batch.decision=coordinator_.disable(left,right);
    batch.emergency_release=true;
    batch.valid=true;
    // Repeated terminal shutdown of a retired world must return the EXACT
    // same receipt, not mint a different identity for its original epoch.
    if(pending_release_)batch.commands.push_back(*pending_release_);
    else batch.commands.push_back({
        CommandKind::release_all,
        admitted_world_generation_!=0u ?
            admitted_world_generation_:mailbox_.generation(),
        next_release_receipt(),0,0});
    return batch;
}
HostBatch HostSession::leave_world(bool left,bool right) {
    HostBatch batch;
    if(!admitted_running_world())return batch;
    return retire_world(left,right,true);
}
HostBatch HostSession::shutdown(bool left,bool right) {
    HostBatch batch;
    if(!mailbox_.on_owner_thread() ||
       (mailbox_.phase()!=RuntimePhase::attached && mailbox_.phase()!=RuntimePhase::running))
        return batch;
    // If the previous epoch already produced a release that has not
    // been acknowledged, preserve THAT generation at terminal shutdown.
    // Do not silently substitute the newer Attached generation.
    batch=release_state(left,right);
    held_.discard_all();
    if(!mailbox_.shutdown())batch.valid=false;
    else {
        configured_=false;
        configured_document_.clear();
        pending_release_.reset();
        admitted_world_generation_=0;
        have_last_tick_=false;
        last_elapsed_ms_=0;
    }
    return batch;
}
} // namespace slinkywinky
