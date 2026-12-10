#include "slinkywinky/session.hpp"

namespace slinkywinky {
HostSession::HostSession(std::array<std::uint32_t,4> seed) : coordinator_(seed) {}
bool HostSession::attach() {
    if(!mailbox_.attach_owner())return false;
    // A fresh attach can never resurrect a prior profile or packet epoch.
    held_.discard_all();
    coordinator_.reset_world();
    configured_=false;
    configured_document_.clear();
    return true;
}
bool HostSession::start_world() {return mailbox_.begin_world();}
std::optional<HostBatch> HostSession::configure(
        const ClientSettings& next,bool physical_left,bool physical_right) {
    // All profile validation, commit and epoch changes occur on the SAME
    // host owner thread. The UI only supplies a value-copied snapshot.
    if(!mailbox_.on_owner_thread())return std::nullopt;
    const auto phase=mailbox_.phase();
    if(phase!=RuntimePhase::attached && phase!=RuntimePhase::running)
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
        if(!mailbox_.world_changed())return std::nullopt;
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
    if(!mailbox_.on_owner_thread() || mailbox_.phase()!=RuntimePhase::running) return false;
    return held_.enqueue(id,received_ms,mailbox_.generation());
}
HostBatch HostSession::tick_impl(TickSnapshot snapshot,const ClientSettings& settings) {
    HostBatch batch;
    if(!mailbox_.on_owner_thread() || mailbox_.phase()!=RuntimePhase::running) return batch;
    const auto gen=mailbox_.generation();
    if(snapshot.generation!=gen || !snapshot.world_valid) {
        // An invalid source frame is a world-epoch boundary, not a harmless
        // skipped tick. The old path omitted release_all and retained queued
        // commands, allowing them to be replayed after a later valid frame.
        // Reuse the canonical owner-thread disable/release transaction.
        batch=release_state(snapshot.mouse_left,snapshot.mouse_right);
        batch.valid=false; // no game-world action may be admitted
        held_.discard_all();
        // Clear all pending producer commands and rotate the generation.
        // A subsequent world MUST explicitly call start_world() again.
        if(!mailbox_.world_changed())batch.commands.clear();
        return batch;
    }
    batch.decision=coordinator_.tick(snapshot,settings.combat);
    auto submit=[&](CommandKind k,float a=0,float b=0){
        if (!mailbox_.submit(k,a,b)) batch.emergency_release=true;
    };
    if(batch.decision.rotation)
        submit(CommandKind::set_rotation,batch.decision.rotation->yaw,batch.decision.rotation->pitch);
    if(batch.decision.left_edge!=KeyEdge::none)
        submit(CommandKind::set_attack,batch.decision.left_held?1.f:0.f);
    if(batch.decision.right_edge!=KeyEdge::none)
        submit(CommandKind::set_block,batch.decision.right_held?1.f:0.f);
    if(batch.decision.attempt_attack) submit(CommandKind::attack_pulse);
    batch.commands=mailbox_.drain();
    if(batch.emergency_release) {
        batch.commands.clear();
        batch.commands.push_back({CommandKind::release_all,gen,0,0,0});
        batch.decision=coordinator_.disable(snapshot.mouse_left,snapshot.mouse_right);
        held_.discard_all();
        batch.valid=false;
        return batch;
    }
    if(settings.backtrack_enabled) {
        batch.released_packet_notices=held_.expire(snapshot.elapsed_ms,settings.backtrack_ms,gen);
    } else {
        batch.released_packet_notices=held_.release_all(gen);
    }
    batch.valid=!batch.emergency_release;
    return batch;
}
HostBatch HostSession::release_state(bool left,bool right) {
    HostBatch batch;
    batch.decision=coordinator_.disable(left,right);
    batch.emergency_release=true;
    batch.valid=true;
    batch.commands.push_back({CommandKind::release_all,mailbox_.generation(),0,0,0});
    return batch;
}
HostBatch HostSession::leave_world(bool left,bool right) {
    HostBatch batch;
    if(!mailbox_.on_owner_thread() || mailbox_.phase()!=RuntimePhase::running) return batch;
    batch=release_state(left,right);
    held_.discard_all();
    if(!mailbox_.world_changed()) batch.valid=false;
    return batch;
}
HostBatch HostSession::shutdown(bool left,bool right) {
    HostBatch batch;
    if(!mailbox_.on_owner_thread() ||
       (mailbox_.phase()!=RuntimePhase::attached && mailbox_.phase()!=RuntimePhase::running))
        return batch;
    batch=release_state(left,right);
    held_.discard_all();
    if(!mailbox_.shutdown())batch.valid=false;
    else {
        configured_=false;
        configured_document_.clear();
    }
    return batch;
}
} // namespace slinkywinky
