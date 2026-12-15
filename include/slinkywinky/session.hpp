#pragma once
#include "slinkywinky/combat.hpp"
#include "slinkywinky/settings.hpp"
#include "slinkywinky/source_packet.hpp"
#include <array>
#include <mutex>
#include <optional>
#include <string>
#include <vector>

namespace slinkywinky {
// Strictly offline value-only source requests. No runtime game-side
// dispatchers, key writes or synthetic mailbox commands are created.
struct HostMovementEvent22 {
    std::uint64_t generation=0;
    std::uint64_t sequence=0;
    bool world_valid=false;
    bool player_valid=false;
    StrafeMotionInput strafe{};
    FastAccelInput fast_accel{};
};
enum class HostMotionOwner { None, Strafe, FastAccel };
struct HostMotionDecision {
    HostMotionOwner owner=HostMotionOwner::None;
    std::optional<StrafeMotionProposal> proposed_motion{};
};
// One first-party, value-only observed movement-key event. The two
// independent candidate controllers cannot claim different source key
// baselines or silently overwrite each other's proposals.
struct HostInputEvent0 {
    std::uint64_t generation=0;
    std::uint64_t sequence=0;
    bool world_valid=false;
    bool player_valid=false;
    NullMoveInput null_move{};
    InstantStopInput instant_stop{};
};
struct HostInputProposal {
    std::array<std::optional<bool>,kMovementKeys> key_overrides{};
    InstantStopChoice instant_stop_choice=InstantStopChoice::none;
    bool null_move_consulted=false;
    bool instant_stop_consulted=false;
};
// One authoritative event-0 receipt for Safe Walk, Null Move and Instant
// Stop. The existing individual methods remain available for independent
// offline consumers; this compound entry does not write game state.
struct HostSourceEvent0 {
    std::uint64_t generation=0,sequence=0;
    bool world_valid=false,player_valid=false;
    HostInputEvent0 input{};
    SafeWalkInput safe_walk{};
};
struct HostSourceDecision0 {
    HostInputProposal input{};
    SafeWalkDecision safe_walk{};
};
// Source event-14 shares one value-only observation receipt.
struct HostInteractionEvent14 {
    std::uint64_t generation=0,sequence=0;
    bool world_valid=false,player_valid=false;
    NoHitDelayInput no_hit_delay{};
    ItemUseFixInput item_use_fix{};
};
struct HostInteractionDecision14 {
    NoHitDelayDecision no_hit_delay{};
    ItemUseFixDecision item_use_fix{};
    bool no_hit_delay_consulted=false,item_use_fix_consulted=false;
};
// Canonical same-source read-only event groups. Existing individual
// methods remain available for independent offline model consumers.
// Grouped admission fences source phase mixing and delayed restoration.
struct HostSourceEvent21 {
    std::uint64_t generation=0,sequence=0;
    bool world_valid=false,player_valid=false;
    bool sprinting=false;
    NoSlowInput no_slow{};
};
struct HostSourceEvent14 {
    std::uint64_t generation=0,sequence=0;
    bool world_valid=false,player_valid=false;
    KeepSprintAttackInput keep_sprint{};
    NoHitDelayInput no_hit_delay{};
    ItemUseFixInput item_use_fix{};
};
struct HostSourceDecision14 {
    KeepSprintAttackDecision keep_sprint{};
    HostInteractionDecision14 interaction{};
};
struct HostSourceEvent15 {
    std::uint64_t generation=0,sequence=0;
    // Explicit event-14 source receipt, never inferred from an arbitrary
    // later monotonically increasing callback sequence.
    std::uint64_t originating_attack_sequence=0;
    bool world_valid=false,player_valid=false;
    KeepSprintPostInput keep_sprint{};
    ItemUseFixInput item_use_fix{};
};
struct HostSourceDecision15 {
    KeepSprintPostDecision keep_sprint{};
    ItemUseFixDecision item_use_fix{};
};
struct HostBatch {
    CombatResult decision;
    std::vector<Command> commands;
    std::vector<PacketNotice> released_packet_notices;
    bool emergency_release = false;
    bool valid = false;
};

// Glue layer for an *explicitly authorized* host, not an injector. The host
// must apply decisions on the exact Minecraft client thread. No game API calls.
// Initial detached -> attached owner claims are serialized in attach()
// by this class. All later HostSession source/profile/packet/lifecycle
// queries remain owner-thread confined. RuntimeMailbox's separate
// thread-safe producer queue never grants consumers permission to read
// HostSession's mutable policy fields.
class HostSession {
public:
    explicit HostSession(std::array<std::uint32_t,4> seed);
    bool attach();
    // A retired epoch cannot be rearmed while its release_all receipt is
    // outstanding. A controlled host must FIRST apply the returned release
    // to its own state, THEN explicitly acknowledge that exact command.
    // The same contract now also applies across terminal shutdown ->
    // attach. A stopped host can ACK its exact terminal release once,
    // but no new attach is admitted until then.
    bool start_world();
    bool acknowledge_release_applied(const Command& applied_release);
    // Independently specified, owner-thread-only profile transaction.
    // The caller MUST transfer a value-copy from its GUI/settings owner,
    // never a live MenuState reference. Profiles are validated once at
    // admission; no per-tick file access, parsing or allocation is added.
    //
    // A changed profile in an active world returns exactly one release_all
    // for the previous generation, retires all pending state, and requires
    // explicit, acknowledged release before start_world() can resume.
    // The host is responsible for executing the returned release on its
    // admitted thread. This model can validate a host-supplied receipt,
    // not independently attest physical input or gameplay state.
    // nullopt means invalid profile or non-owner/invalid lifecycle phase;
    // on refusal, neither the profile nor the world state is changed.
    std::optional<HostBatch> configure(const ClientSettings& next,
                                       bool physical_left,bool physical_right);
    // Canonical configured runtime: cannot run without an admitted profile.
    HostBatch tick(TickSnapshot observation);
    // Legacy standalone offline-only entry; cannot override a configured
    // session. Retained for existing independent model consumers.
    HostBatch tick(TickSnapshot observation, const ClientSettings& settings);
    // Synchronous owner events retain their legacy API. Delayed source
    // packet notices carry the original observation's world epoch.
    // Source event-21 Sprint observation precedes event-22. These
    // methods only accept the admitted configured world and owner thread.
    // A changed profile/world resets all candidate motion state.
    bool observe_event21_sprint(std::uint64_t generation,
                                std::uint64_t sequence,bool sprinting);
    std::optional<HostMotionDecision> evaluate_event22(
                                const HostMovementEvent22& event);
    std::optional<SafeWalkDecision> evaluate_safe_walk_event0(
                                std::uint64_t generation,
                                std::uint64_t sequence,
                                const SafeWalkInput& input);
    // Canonical source-event-0 input ownership: combines Null Move and
    // Instant Stop without choosing an invented conflict priority.
    // On a conflict, neither stateful controller advances.
    std::optional<HostInputProposal> evaluate_input_event0(
                                const HostInputEvent0& source);
    // Compound source event-0 admission: reject malformed, conflicting
    // or stale input without consuming Safe Walk's independent sequence.
    // No original-client action or physical input authority is implied.
    std::optional<HostSourceDecision0> evaluate_source_event0(
                                const HostSourceEvent0& source);
    // Keep Sprint's distinct source event-14, -15, -17 callback phases.
    // Same owner, world and monotonic source sequence, no game action.
    std::optional<KeepSprintAttackDecision> keep_sprint_event14(
                                std::uint64_t generation,
                                std::uint64_t sequence,
                                const KeepSprintAttackInput& source);
    std::optional<KeepSprintPostDecision> keep_sprint_event15(
                                std::uint64_t generation,
                                std::uint64_t sequence,
                                const KeepSprintPostInput& source);
    std::optional<KeepSprintUpdateDecision> keep_sprint_event17(
                                std::uint64_t generation,
                                std::uint64_t sequence,
                                const KeepSprintUpdateInput& source);
    // All values are read-only policy proposals. No game/JNI action authority.
    std::optional<NoSlowDecision> evaluate_no_slow_event21(
        std::uint64_t gen,std::uint64_t sequence,const NoSlowInput& source);
    std::optional<NoUseDelayDecision> evaluate_no_use_delay_event18(
        std::uint64_t gen,std::uint64_t sequence,const NoUseDelayInput& source);
    std::optional<HostInteractionDecision14> evaluate_interaction_event14(
        const HostInteractionEvent14& source);
    std::optional<ItemUseFixDecision> evaluate_item_use_event15(
        std::uint64_t gen,std::uint64_t sequence,const ItemUseFixInput& source);
    // Preferred compound callback admission: one observed source event
    // updates all applicable first-party policies together. Invalid
    // observations do not partially advance another policy's state.
    std::optional<NoSlowDecision> evaluate_source_event21(
        const HostSourceEvent21& source);
    std::optional<HostSourceDecision14> evaluate_source_event14(
        const HostSourceEvent14& source);
    std::optional<HostSourceDecision15> evaluate_source_event15(
        const HostSourceEvent15& source);
    // Authenticated-by-host value-only event-2/3 source observation.
    // Packet direction and payload consistency are validated atomically.
    // The returned suppression flags are NOT executable network actions.
    std::optional<PacketPolicyDecision> evaluate_packet_event(
        const SourcePacketEvent& source);
    bool queue_packet_notice(std::uint32_t id, std::uint64_t received_ms);
    bool queue_packet_notice_for_generation(std::uint64_t source_generation,
                                             std::uint32_t id,
                                             std::uint64_t received_ms);
    HostBatch leave_world(bool physical_left, bool physical_right);
    HostBatch shutdown(bool physical_left, bool physical_right);
    RuntimeMailbox& mailbox() noexcept { return mailbox_; }
private:
    // Only attach() uses this lock: it serializes the FIRST detached
    // owner claim before the host's non-atomic profile/release fields are
    // inspected. All other HostSession operations remain creator-thread
    // confined through RuntimeMailbox; this is not a second mailbox.
    std::mutex attach_claim_mutex_;
    RuntimeMailbox mailbox_{512};
    CombatCoordinator coordinator_;
    PacketHoldQueue held_{128};
    StrafeController strafe_model_{};
    FastAccelController accel_model_{};
    SafeWalkController safe_walk_model_{};
    NullMoveController null_move_model_{};
    InstantStopController instant_stop_model_{};
    KeepSprintController keep_sprint_model_{};
    NoSlowController no_slow_model_{};
    NoHitDelayController no_hit_delay_model_{};
    ItemUseFixController item_use_fix_model_{};
    NoUseDelayController no_use_delay_model_{};
    NoItemReleasePolicy no_item_release_model_{};
    std::uint64_t last_packet_in_sequence_=0;
    std::uint64_t last_packet_out_sequence_=0;
    std::uint64_t last_no_slow_sequence_=0;
    std::uint64_t last_no_use_delay_sequence_=0;
    std::uint64_t last_interaction_attack_sequence_=0;
    std::uint64_t last_item_use_after_sequence_=0;
    std::uint64_t last_item_use_after_attack_sequence_=0;
    std::uint64_t last_input_event0_sequence_=0;
    std::uint64_t last_keep_attack_sequence_=0;
    std::uint64_t last_keep_post_sequence_=0;
    // One source post-attack receipt per admitted attack event, even when
    // different source sequences refer to the same attack.
    std::uint64_t last_keep_post_attack_sequence_=0;
    std::uint64_t last_keep_update_sequence_=0;
    std::uint64_t observed_sprint_sequence_=0;
    std::uint64_t last_event22_sequence_=0;
    std::uint64_t last_safe_walk_sequence_=0;
    void reset_source_policies() noexcept;
    ClientSettings configured_settings_{};
    std::string configured_document_;
    bool configured_=false;
    // One canonical owner-thread release receipt (including its unique
    // process-local sequence) until explicitly applied/acknowledged.
    // Generation alone is not a receipt: unrelated host sessions can
    // retire the same generation. This does not confer game authority.
    std::optional<Command> pending_release_;
    // Terminal shutdown does not prove that the receiving host actually
    // released synthetic state. Retain the exact old-world release receipt
    // even while RuntimeMailbox is stopped, until separately acknowledged.
    // This is local host-supplied admission, not physical-release proof.
    std::optional<Command> terminal_release_;
    // A HostSession-admitted world generation, distinct from the raw
    // RuntimeMailbox phase/generation (which legacy clients can still
    // mutate through mailbox()). A direct low-level world rotation must
    // never grant this host a new dispatch/packet/profile epoch without
    // its own release-before-rearm transaction. Zero means no active
    // HostSession world has been admitted.
    std::uint64_t admitted_world_generation_=0;
    bool admitted_running_world() const;
    // Owner-thread source-clock fence. An elapsed-time rewind in a live
    // generation invalidates queued commands and delayed packet identities.
    std::uint64_t last_elapsed_ms_=0;
    bool have_last_tick_=false;
    HostBatch tick_impl(TickSnapshot observation,
                        const ClientSettings& settings);
    HostBatch release_state(bool physical_left, bool physical_right);
    bool retire_generation(const Command& release);
    // Canonical exit for explicit world leave and fail-closed invalid frames,
    // time rewinds, or mailbox submission failures. Retires the command
    // generation and requires an explicit start_world before new actions.
    HostBatch retire_world(bool physical_left, bool physical_right,
                           bool explicit_leave);
};
} // namespace slinkywinky
