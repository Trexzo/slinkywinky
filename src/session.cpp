#include "slinkywinky/session.hpp"
#include <atomic>
#include <cmath>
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
// A grouped source event must be admitted atomically; malformed Java
// counters are not real player or click observations. Validate before
// consuming either independent policy's source receipt or pending state.
bool valid_hit_delay_source(const NoHitDelayInput& source) noexcept {
    return source.left_click_counter>=0 &&
           source.target_type_ordinal>=0;
}
bool valid_sprint_post_source(const KeepSprintPostInput& source) noexcept {
    return source.ticks_existed>=0 && source.last_attacker_time>=0;
}
}

HostSession::HostSession(std::array<std::uint32_t,4> seed) : coordinator_(seed) {}
void HostSession::reset_source_policies() noexcept {
    strafe_model_.reset();
    null_move_model_.reset();
    instant_stop_model_.reset();
    keep_sprint_model_.reset();
    item_use_fix_model_.reset();
    no_use_delay_model_.reset();
    no_item_release_model_.reset();
    last_packet_in_sequence_=0;
    last_packet_out_sequence_=0;
    last_no_slow_sequence_=0;
    last_no_use_delay_sequence_=0;
    last_interaction_attack_sequence_=0;
    last_item_use_after_sequence_=0;
    last_item_use_after_attack_sequence_=0;
    last_input_event0_sequence_=0;
    last_keep_attack_sequence_=0;
    last_keep_post_sequence_=0;
    last_keep_post_attack_sequence_=0;
    last_keep_update_sequence_=0;
    observed_sprint_sequence_=0;
    last_event22_sequence_=0;
    last_safe_walk_sequence_=0;
}
bool HostSession::admitted_running_world() const {
    // The mailbox itself is a low-level public compatibility interface.
    // Its raw phase/epoch cannot authorize a HostSession world implicitly.
    return mailbox_.on_owner_thread() &&
           admitted_world_generation_!=0u &&
           mailbox_.phase()==RuntimePhase::running &&
           mailbox_.generation()==admitted_world_generation_;
}
bool HostSession::attach() {
    // The mailbox's own internal lock serializes low-level attach_owner,
    // but our HostSession release/profile fields were inspected BEFORE
    // that lock. Concurrent first-time claimants could race those
    // non-atomic reads. Serialize exactly this claim transaction.
    std::lock_guard<std::mutex> claim(attach_claim_mutex_);
    // A caller that stopped the raw mailbox without HostSession::shutdown
    // has NOT supplied a release receipt for the active host world. Never
    // let that unverified lifecycle loss silently rearm the same session.
    // Detached is the sole initial owner-acquisition phase. Once a
    // mailbox has an owner, an off-thread reattach may not read the
    // HostSession's non-atomic release/profile state, even in Stopped.
    // Initial detached attachment is serialized above; later off-owner
    // calls refuse without reading mutable session state.
    if(mailbox_.phase()!=RuntimePhase::detached &&
       !mailbox_.on_owner_thread())return false;
    if(admitted_world_generation_!=0u || pending_release_ ||
       terminal_release_ || !mailbox_.attach_owner())return false;
    // A fresh attach can never resurrect a prior profile or packet epoch.
    held_.discard_all();
    coordinator_.reset_world();
    reset_source_policies();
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
       terminal_release_ || admitted_world_generation_!=0u ||
       !mailbox_.begin_world())return false;
    admitted_world_generation_=mailbox_.generation();
    reset_source_policies();
    have_last_tick_=false;
    last_elapsed_ms_=0;
    return admitted_world_generation_!=0u;
}
bool HostSession::acknowledge_release_applied(
        const Command& applied_release) {
    // Source receipt only: only the owner can attest a release. Neither
    // this API nor the host model can observe a physical OS/game action.
    if(!mailbox_.on_owner_thread())return false;
    const auto phase=mailbox_.phase();
    if(phase==RuntimePhase::stopped) {
        // Shutdown of Running increments the generation once; shutdown
        // after world_changed (Attached) increments it twice relative to
        // the retained previous-world release. A raw bypass may have
        // incremented it further; use exact non-reused receipt identity
        // rather than presuming any particular count for such cases.
        if(!terminal_release_ ||
           !same_release(applied_release,*terminal_release_) ||
           mailbox_.generation()<=terminal_release_->generation)
            return false;
        terminal_release_.reset();
        return true;
    }
    if(phase!=RuntimePhase::attached || !pending_release_ ||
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
    if(!mailbox_.on_owner_thread() || pending_release_ ||
       !admitted_running_world() ||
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
    if(!mailbox_.on_owner_thread() || pending_release_ ||
       terminal_release_)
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
    reset_source_policies();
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
bool HostSession::observe_event21_sprint(
        std::uint64_t gen,std::uint64_t sequence,bool sprinting) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || sequence==0 ||
       sequence<=observed_sprint_sequence_ ||
       sequence<=last_event22_sequence_)return false;
    observed_sprint_sequence_=sequence;
    strafe_model_.observe_sprinting(sprinting);
    return true;
}
std::optional<HostMotionDecision> HostSession::evaluate_event22(
        const HostMovementEvent22& event) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !event.world_valid || !event.player_valid ||
       event.generation!=admitted_world_generation_ ||
       event.sequence==0 || event.sequence<=last_event22_sequence_ ||
       (observed_sprint_sequence_ && event.sequence<observed_sprint_sequence_))
        return std::nullopt;
    const auto& a=event.strafe;
    const auto& b=event.fast_accel;
    // Two independent policies MUST operate on exactly one source motion
    // value. Never silently arbitrate proposals from conflicting snapshots.
    if(a.forward!=b.forward || a.strafe!=b.strafe ||
       a.on_ground!=b.on_ground ||
       a.motion_x!=b.motion_x || a.motion_y!=b.motion_y ||
       a.motion_z!=b.motion_z ||
       !std::isfinite(a.forward) || !std::isfinite(a.strafe) ||
       !std::isfinite(a.motion_x) || !std::isfinite(a.motion_y) ||
       !std::isfinite(a.motion_z))return std::nullopt;
    HostMotionDecision answer;
    if(configured_settings_.strafe_enabled) {
        auto typed=a;
        typed.settings=configured_settings_.strafe;
        const auto candidate=strafe_model_.evaluate(typed).proposed_motion;
        if(candidate) {
            answer.owner=HostMotionOwner::Strafe;
            answer.proposed_motion=*candidate;
        }
    }
    if(configured_settings_.fast_accel_enabled) {
        auto typed=b;
        typed.settings=configured_settings_.fast_accel;
        const auto candidate=accel_model_.evaluate(typed).proposed_motion;
        if(candidate && !answer.proposed_motion) {
            answer.owner=HostMotionOwner::FastAccel;
            answer.proposed_motion=StrafeMotionProposal{
                candidate->x,candidate->y,candidate->z};
        }
    }
    // A successfully evaluated source sequence is consumed even when
    // both policies are disabled or return no movement proposal.
    last_event22_sequence_=event.sequence;
    return answer;
}
std::optional<SafeWalkDecision> HostSession::evaluate_safe_walk_event0(
        std::uint64_t gen,std::uint64_t sequence,
        const SafeWalkInput& input) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || sequence==0 ||
       sequence<=last_safe_walk_sequence_ || !input.in_game ||
       !std::isfinite(input.pitch_degrees) ||
       !std::isfinite(input.move_forward) ||
       !std::isfinite(input.motion_x) ||
       !std::isfinite(input.motion_y) ||
       !std::isfinite(input.motion_z))
        return std::nullopt;
    last_safe_walk_sequence_=sequence;
    if(!configured_settings_.safe_walk_enabled)return SafeWalkDecision{};
    auto typed=input;
    typed.settings=configured_settings_.safe_walk;
    return safe_walk_model_.evaluate(typed);
}
std::optional<HostInputProposal> HostSession::evaluate_input_event0(
        const HostInputEvent0& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !source.world_valid || !source.player_valid ||
       source.generation!=admitted_world_generation_ ||
       source.sequence==0 ||
       source.sequence<=last_input_event0_sequence_)return std::nullopt;
    const auto& a=source.null_move;
    const auto& b=source.instant_stop;
    if(!a.in_game || !b.in_game || a.ticks_existed<0 ||
       a.game_pressed[static_cast<unsigned>(MoveKey::forward)]!=
           b.forward_pressed ||
       a.physically_held!=b.physically_held ||
       !std::isfinite(b.motion_x) || !std::isfinite(b.motion_z) ||
       !std::isfinite(b.yaw_degrees) ||
       !std::isfinite(b.land_movement_factor) ||
       std::abs(b.motion_x)>1024.0 || std::abs(b.motion_z)>1024.0 ||
       b.land_movement_factor<0.f || b.land_movement_factor>1.f)
        return std::nullopt;
    // Evaluate a single source event transactionally. A conflicting pair
    // of key states is REFUSED, not won by an invented original priority.
    // Copying these bounded state machines makes rejection nonmutating.
    auto nextNull=null_move_model_;
    auto nextStop=instant_stop_model_;
    HostInputProposal combined;
    if(configured_settings_.null_move_enabled) {
        const auto candidate=nextNull.evaluate(a);
        combined.key_overrides=candidate.overrides;
        combined.null_move_consulted=true;
    }
    if(configured_settings_.instant_stop_enabled) {
        const auto candidate=nextStop.evaluate(b);
        combined.instant_stop_choice=candidate.choice;
        combined.instant_stop_consulted=true;
        for(std::size_t key=0;key<kMovementKeys;++key) {
            if(!candidate.overrides[key])continue;
            if(combined.key_overrides[key] &&
               combined.key_overrides[key]!=candidate.overrides[key])
                return std::nullopt; // no partial key or phase commit
            combined.key_overrides[key]=candidate.overrides[key];
        }
    }
    null_move_model_=nextNull;
    instant_stop_model_=nextStop;
    last_input_event0_sequence_=source.sequence;
    return combined;
}
// The three independently maintained event-0 policies observe one source
// epoch. A rejected Null Move / Instant Stop key conflict must not consume
// the Safe Walk receipt, or a corrected same-event snapshot could advance
// only two of the three controllers. Safe Walk is pure and modifies only its
// local monotonic source-sequence floor; restore that floor if the joint
// input policy rejects. Neither branch performs an external game action.
std::optional<HostSourceDecision0> HostSession::evaluate_source_event0(
        const HostSourceEvent0& source) {
    if(!mailbox_.on_owner_thread() ||
       !source.world_valid || !source.player_valid ||
       source.generation==0 || source.sequence==0 ||
       source.generation!=source.input.generation ||
       source.sequence!=source.input.sequence ||
       !source.input.world_valid || !source.input.player_valid)
        return std::nullopt;
    const auto previous_safe_walk=last_safe_walk_sequence_;
    const auto edge=evaluate_safe_walk_event0(
        source.generation,source.sequence,source.safe_walk);
    if(!edge)return std::nullopt;
    const auto keys=evaluate_input_event0(source.input);
    if(!keys) {
        // The other input controllers preflight and copy their state
        // before any commit; an invalid/conflicting source is nonmutating.
        last_safe_walk_sequence_=previous_safe_walk;
        return std::nullopt;
    }
    return HostSourceDecision0{*keys,*edge};
}
std::optional<KeepSprintAttackDecision> HostSession::keep_sprint_event14(
        std::uint64_t gen,std::uint64_t seq,
        const KeepSprintAttackInput& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || !source.in_game ||
       !source.player_present || seq==0 ||
       seq<=last_keep_attack_sequence_ ||
       seq<last_keep_post_sequence_ ||
       seq<last_keep_update_sequence_)
        return std::nullopt;
    last_keep_attack_sequence_=seq;
    if(!configured_settings_.keep_sprint_enabled)
        return KeepSprintAttackDecision{};
    return keep_sprint_model_.on_attack(source);
}
std::optional<KeepSprintPostDecision> HostSession::keep_sprint_event15(
        std::uint64_t gen,std::uint64_t seq,
        const KeepSprintPostInput& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || !source.player_present ||
       !valid_sprint_post_source(source) ||
       seq==0 || last_keep_attack_sequence_==0 ||
       seq<last_keep_attack_sequence_ ||
       seq<=last_keep_post_sequence_ ||
       // A repeated post under a new source sequence must not re-scale
       // the previous saved motion or schedule a second Sprint reapply.
       last_keep_post_attack_sequence_==last_keep_attack_sequence_ ||
       seq<last_keep_update_sequence_)
        return std::nullopt;
    last_keep_post_sequence_=seq;
    last_keep_post_attack_sequence_=last_keep_attack_sequence_;
    if(!configured_settings_.keep_sprint_enabled)
        return KeepSprintPostDecision{};
    auto checked=source;
    checked.require_on_ground=configured_settings_.keep_sprint_require_ground;
    checked.allow_reduce=configured_settings_.keep_sprint_allow_reduce;
    checked.motion_multiplier=configured_settings_.keep_sprint_multiplier;
    return keep_sprint_model_.on_attack_post(checked);
}
std::optional<KeepSprintUpdateDecision> HostSession::keep_sprint_event17(
        std::uint64_t gen,std::uint64_t seq,
        const KeepSprintUpdateInput& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || seq==0 ||
       last_keep_post_sequence_==0 ||
       seq<last_keep_post_sequence_ ||
       seq<=last_keep_update_sequence_)
        return std::nullopt;
    last_keep_update_sequence_=seq;
    if(!configured_settings_.keep_sprint_enabled)
        return KeepSprintUpdateDecision{};
    return keep_sprint_model_.on_player_update(source);
}
// Canonical source-event interaction policies: value-only decisions.
std::optional<NoSlowDecision> HostSession::evaluate_no_slow_event21(
        std::uint64_t gen,std::uint64_t seq,const NoSlowInput& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || !seq ||
       seq<=last_no_slow_sequence_ ||
       !std::isfinite(source.strafe) || !std::isfinite(source.forward))
        return std::nullopt;
    NoSlowDecision out{false,source.strafe,source.forward};
    if(configured_settings_.no_slow_enabled) {
        auto typed=source;
        typed.settings=configured_settings_.no_slow;
        out=no_slow_model_.evaluate(typed);
    }
    last_no_slow_sequence_=seq;
    return out;
}
std::optional<NoUseDelayDecision> HostSession::evaluate_no_use_delay_event18(
        std::uint64_t gen,std::uint64_t seq,const NoUseDelayInput& source) {
    // Invalid source values never enter the stateful controller.
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || !seq ||
       seq<=last_no_use_delay_sequence_ ||
       !source.in_game || source.selected_slot<0 ||
       source.selected_slot>8 || source.use_ticks_left<0 ||
       source.use_ticks_left>72000)
        return std::nullopt;
    NoUseDelayDecision out{};
    if(configured_settings_.no_use_delay_enabled) {
        auto typed=source;
        typed.allow_desync=configured_settings_.no_use_delay_allow_desync;
        out=no_use_delay_model_.evaluate(typed);
    }
    last_no_use_delay_sequence_=seq;
    return out;
}
std::optional<HostInteractionDecision14> HostSession::evaluate_interaction_event14(
        const HostInteractionEvent14& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !source.world_valid || !source.player_valid ||
       source.generation!=admitted_world_generation_ ||
       !source.sequence ||
       source.sequence<=last_interaction_attack_sequence_ ||
       source.sequence<=last_item_use_after_sequence_ ||
       !valid_hit_delay_source(source.no_hit_delay))
        return std::nullopt;
    HostInteractionDecision14 out{};
    if(configured_settings_.no_hit_delay_enabled) {
        auto typed=source.no_hit_delay;
        typed.mode=configured_settings_.no_hit_delay_mode;
        out.no_hit_delay=no_hit_delay_model_.evaluate(typed);
        out.no_hit_delay_consulted=true;
    }
    if(configured_settings_.item_use_fix_enabled) {
        // The independent candidate's skip=true before hook leaves its
        // old pending flag unchanged. A new source attack MUST NOT inherit
        // restoration state from a different event-14 observation.
        item_use_fix_model_.reset();
        out.item_use_fix=item_use_fix_model_.before(source.item_use_fix);
        out.item_use_fix_consulted=true;
    }
    last_interaction_attack_sequence_=source.sequence;
    return out;
}
std::optional<ItemUseFixDecision> HostSession::evaluate_item_use_event15(
        std::uint64_t gen,std::uint64_t seq,const ItemUseFixInput& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       gen!=admitted_world_generation_ || !seq ||
       !last_interaction_attack_sequence_ ||
       seq<last_interaction_attack_sequence_ ||
       seq<=last_item_use_after_sequence_ ||
       last_item_use_after_attack_sequence_==last_interaction_attack_sequence_)
        return std::nullopt;
    ItemUseFixDecision out{};
    if(configured_settings_.item_use_fix_enabled)
        out=item_use_fix_model_.after(source);
    // One after-source acknowledgement per admitted before-source event.
    last_item_use_after_sequence_=seq;
    last_item_use_after_attack_sequence_=last_interaction_attack_sequence_;
    return out;
}
// One authoritative source receipt across Sprint observation and
// No Slow's input policy. The validation precedes BOTH state updates;
// the established individual API retains separate offline consumers.
std::optional<NoSlowDecision> HostSession::evaluate_source_event21(
        const HostSourceEvent21& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !source.world_valid || !source.player_valid ||
       source.generation!=admitted_world_generation_ ||
       !source.sequence ||
       source.sequence<=observed_sprint_sequence_ ||
       source.sequence<=last_event22_sequence_ ||
       source.sequence<=last_no_slow_sequence_ ||
       !std::isfinite(source.no_slow.strafe) ||
       !std::isfinite(source.no_slow.forward))
        return std::nullopt;
    // No external callback can rotate the epoch on this owner thread
    // between admission and the two value-only policy updates.
    if(!observe_event21_sprint(source.generation,source.sequence,
                               source.sprinting))
        return std::nullopt;
    return evaluate_no_slow_event21(source.generation,source.sequence,
                                    source.no_slow);
}
// A single event-14 receipt covers two independent attack models and
// Keep Sprint. Combined admission never creates a native click or input.
std::optional<HostSourceDecision14> HostSession::evaluate_source_event14(
        const HostSourceEvent14& source) {
    const auto& sprint=source.keep_sprint;
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !source.world_valid || !source.player_valid ||
       source.generation!=admitted_world_generation_ ||
       !source.sequence || !sprint.in_game || !sprint.player_present ||
       source.sequence<=last_keep_attack_sequence_ ||
       source.sequence<last_keep_post_sequence_ ||
       source.sequence<last_keep_update_sequence_ ||
       source.sequence<=last_interaction_attack_sequence_ ||
       source.sequence<=last_item_use_after_sequence_ ||
       !valid_hit_delay_source(source.no_hit_delay) ||
       !std::isfinite(sprint.motion.x) ||
       !std::isfinite(sprint.motion.y) ||
       !std::isfinite(sprint.motion.z))
        return std::nullopt;
    const HostInteractionEvent14 interaction{
        source.generation,source.sequence,source.world_valid,
        source.player_valid,source.no_hit_delay,source.item_use_fix};
    const auto sprintResult=keep_sprint_event14(
        source.generation,source.sequence,sprint);
    const auto interactionResult=evaluate_interaction_event14(interaction);
    // Both source admissions were validated before either update.
    if(!sprintResult || !interactionResult)return std::nullopt;
    return HostSourceDecision14{*sprintResult,*interactionResult};
}
// Exact attack provenance disallows a delayed event-15 from restoring
// the previous attack after a new event-14 was observed. Both policies
// share the one source event-15 receipt and fail as a group.
std::optional<HostSourceDecision15> HostSession::evaluate_source_event15(
        const HostSourceEvent15& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       !source.world_valid || !source.player_valid ||
       source.generation!=admitted_world_generation_ ||
       !source.sequence || !source.originating_attack_sequence ||
       !source.keep_sprint.player_present ||
       source.originating_attack_sequence!=last_keep_attack_sequence_ ||
       source.originating_attack_sequence!=last_interaction_attack_sequence_ ||
       source.sequence<source.originating_attack_sequence ||
       source.sequence<=last_keep_post_sequence_ ||
       source.sequence<last_keep_update_sequence_ ||
       last_keep_post_attack_sequence_==last_keep_attack_sequence_ ||
       source.sequence<=last_item_use_after_sequence_ ||
       last_item_use_after_attack_sequence_==last_interaction_attack_sequence_ ||
       !valid_sprint_post_source(source.keep_sprint))
        return std::nullopt;
    const auto sprintResult=keep_sprint_event15(
        source.generation,source.sequence,source.keep_sprint);
    const auto itemResult=evaluate_item_use_event15(
        source.generation,source.sequence,source.item_use_fix);
    if(!sprintResult || !itemResult)return std::nullopt;
    return HostSourceDecision15{*sprintResult,*itemResult};
}
std::optional<PacketPolicyDecision> HostSession::evaluate_packet_event(
        const SourcePacketEvent& source) {
    if(!mailbox_.on_owner_thread() || !configured_ ||
       !admitted_running_world() ||
       source.generation!=admitted_world_generation_ ||
       !valid_source_packet(source))return std::nullopt;
    const bool incoming=source.direction==SourcePacketDirection::Incoming;
    auto& previous=incoming?last_packet_in_sequence_:
                            last_packet_out_sequence_;
    if(source.sequence<=previous)return std::nullopt;
    PacketPolicyDecision result{};
    result.no_item_release_consulted=
        !incoming && configured_settings_.no_item_release_enabled;
    result.ping_fix_consulted=configured_settings_.ping_fix_enabled;
    if(result.no_item_release_consulted)
        result.suppress_release_proposed=no_item_release_model_.evaluate(
            source,configured_settings_.no_item_release_mode);
    if(result.ping_fix_consulted)
        result.suppress_keepalive_proposed=
            PingFixPolicy::propose_suppress(source);
    // The existing persisted GUI Velocity settings and original first-
    // party decide_velocity policy now share this SAME incoming packet
    // source identity and monotonic sequence as Ping Fix. A malformed
    // velocity or wrong-player packet was already rejected above without
    // advancing the source cursor. A chance miss still consumes the
    // valid event exactly once; a second packet listener cannot replay it.
    result.velocity_consulted=
        source.kind==SourcePacketKind::ServerVelocity &&
        configured_settings_.velocity.enabled;
    if(result.velocity_consulted)
        result.proposed_velocity=decide_velocity(
            *source.local_velocity,configured_settings_.velocity,
            source.velocity_unit_random);
    // Disabled policies are inert: a source receipt is still consumed,
    // but no cancelled packet, JVM value or network state is emitted.
    result.release_armed=no_item_release_model_.armed();
    previous=source.sequence;
    return result;
}
bool HostSession::queue_packet_notice(std::uint32_t id,std::uint64_t received_ms) {
    // The raw mailbox has a thread-safe epoch getter; this host still
    // must not fetch/stamp another owner’s current world for a producer.
    if(!mailbox_.on_owner_thread())return false;
    return queue_packet_notice_for_generation(
        mailbox_.generation(),id,received_ms);
}
bool HostSession::queue_packet_notice_for_generation(
        std::uint64_t source_generation,std::uint32_t id,
        std::uint64_t received_ms) {
    if(!mailbox_.on_owner_thread() || source_generation==0u ||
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
    reset_source_policies();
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
    if(!mailbox_.on_owner_thread() || terminal_release_ ||
       (mailbox_.phase()!=RuntimePhase::attached && mailbox_.phase()!=RuntimePhase::running))
        return batch;
    // If the previous epoch already produced a release that has not
    // been acknowledged, preserve THAT generation at terminal shutdown.
    // Do not silently substitute the newer Attached generation.
    batch=release_state(left,right);
    held_.discard_all();
    if(!mailbox_.shutdown())batch.valid=false;
    else {
        // A terminal stop cannot double as an acknowledgement that
        // release_all was actually applied to the receiving host.
        // Reattach must wait for this exact old-world receipt.
        terminal_release_=batch.commands.front();
        configured_=false;
        reset_source_policies();
        configured_document_.clear();
        pending_release_.reset();
        admitted_world_generation_=0;
        have_last_tick_=false;
        last_elapsed_ms_=0;
    }
    return batch;
}
} // namespace slinkywinky
