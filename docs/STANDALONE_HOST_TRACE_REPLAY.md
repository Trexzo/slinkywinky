# Standalone host-session trace replay

This first-party utility reuses the canonical HostSession, validated ClientSettings,
RuntimeMailbox and world lifecycle. It is not game injection, packet interception,
input automation, or authenticated original-Slinky parity.

Commands, from a built standalone directory:

~~~text
slinkywinky_offline_demo
slinkywinky_offline_demo path/to/profile.conf
slinkywinky_offline_demo --trace path/to/trace.csv
slinkywinky_offline_demo --trace path/to/trace.csv path/to/profile.conf
~~~

Existing default use retains the original 30-row time/attack/edge/rotation CSV
contract, but now exercises the configured HostSession instead of bypassing it.

Trace grammar: one ASCII record per line, comments beginning with #, no quoting.
Event records are exactly "start", "leave", "ack-release" or
"shutdown". Tick records are:

~~~text
tick,time_ms,world_valid,gui_open,mouse_left,mouse_right,holding_weapon,sprinting,hurt_time,last_attacker_time,yaw,pitch,target_distance,target_visible,target_alive
~~~

The line above is the SCHEMA, not a literal data row. The committed acceptance
fixture in tests/fixtures/standalone_host_trace.csv is a valid sample.
Flags use 0/1, time is an unsigned millisecond counter, and target distance
0 means no target with both target flags 0. A positive distance creates a
synthetic independent target at (distance, 0, 0) solely for the existing C++
decision model; this does not read a Minecraft entity.

The runner requires an explicit start, at least one tick and final shutdown.
Leave and shutdown emit release receipts without executing commands. A
source-clock rewind or missing world causes the canonical host to fail
closed. Any nonterminal release from a world leave, changed profile or
fail-closed tick must be explicitly followed by `ack-release` before
a new `start` is accepted. A trace `ack-release` is an explicit controlled
**offline host assertion** that the preceding release receipt was consumed;
the runner does not execute OS input or game actions, so the record does
not attest physical release. Missing, duplicate or unpaired acknowledgements
are rejected rather than silently accepting a new epoch. Per-event CSV
reports validity, generation, attack proposal, command count and release
count. Summary TRACE_REPLAY_PASS displays ticks, starts, release receipts,
attack proposals and refused ticks, not externally observed actions.

The trace is bounded to 10,000 rows of 512 bytes maximum; malformed or
out-of-order records fail with line-numbered errors. The preexisting v1
settings parser validates any supplied profile. Replay never writes files,
runs a game, adds a dispatcher or grants module authority.

This improves reproducibility for independent supported standalone C++ code;
it does not replace Java8, JNI, live original-game, provenance or 66-module
original-parity acceptance gates.

## Explicit profile and delayed-packet transactions

The replay grammar also accepts these offline-only records:

~~~text
profile,standalone_host_disabled.conf
packet,41,100
~~~

`profile` loads a strictly validated version-1 settings document from the
**same directory as the trace**. Only ASCII filenames of at most 96 characters
(letters, digits, dot, underscore and hyphen) are admitted. Path separators,
traversal and absolute paths are refused. An unchanged profile is idempotent.
A changed profile during a running world produces one old-generation release
and requires an explicit `ack-release` and then `start` before further active ticks. The profile event
does not save or modify any file.

`packet` queues only a nonzero 32-bit identity and an unsigned receipt
timestamp in the existing bounded `PacketHoldQueue`; no packet contents are
read, retained, transmitted or intercepted. A packet record requires a
running world. Subsequent tick rows report `packet_releases`, and the final
summary reports accepted profile requests, profile-triggered restarts,
queued packet identities and expired/released identities. Packet notices
remaining at world retirement are discarded rather than replayed.

Trace lines are read with a fixed-size buffer, so even malformed oversized
input is rejected **before** any unbounded line allocation. The added
standalone fixtures exercise idempotent profiles, profile-switch retirement,
packet delay/expiry, refused ticks before explicit restart, unsafe filenames,
invalid event phase and oversized lines. These are native decision receipts,
not genuine network or gameplay operations.

## Canonical release-before-rearm transaction

`HostSession` alone owns its pending old-generation `release_all` receipt,
independent of the low-level, separately synchronized `RuntimeMailbox`.
Every retire path (explicit leave, source-clock rewind, invalid world,
command saturation and running-profile replacement) records exactly one
pending release `Command` (not merely its world generation). No host
start, profile change, tick or packet notice can proceed until the same
owner explicitly calls `acknowledge_release_applied` with the exact returned
release identity (kind, old world generation, nonzero process-local sequence
and zero payload). Wrong-thread, wrong-session, stale-generation, duplicate
and malformed acknowledgements are refused without advancing the profile
or generation.

Shutdown is always available as terminal recovery and preserves the
unacknowledged old-generation release identity; it invalidates outstanding
acknowledgements across reattachment. The running epoch is never implicitly
reactivated by changing settings. This is a first-party standalone contract,
not proof of physical key release or a connection to Minecraft gameplay.

The existing `standalone_host_trace_replay`, profile+packet, rewind and
negative CTests exercise the exact executable runner with the new explicit
`ack-release` record. `tests/test_session.cpp` also tests wrong owner,
wrong type/sequence/generation, replay, terminal shutdown and a low-level
mailbox misuse without allowing a HostSession tick or packet operation.

## Cross-session release identity and owner lifetime

A release previously carried sequence zero, so two independently controlled
`HostSession` instances at the same mailbox generation produced identical
`release_all` values. A receipt issued by the *other* host could satisfy
the pending release of the first, even though no confirmation for its own
release had been provided.

The existing session now retains the entire immutable release `Command`,
including a nonzero, monotonic **process-local** sequence assigned only
when a new out-of-band release is produced. Assignment is synchronized
across sessions and independent owner threads using a single local atomic
counter. A retirement acknowledges only its own exact command. Terminal
shutdown reuses any outstanding old-world receipt rather than minting a
second receipt, and reattachment revokes the old one. A consumed receipt
cannot rearm the same session twice. The counter refuses wraparound;
exhaustion cannot silently rearm a host.

This is a deterministic transaction identity for *cooperating standalone
hosts in one process*, not a secret, authentication credential, cross-process
identifier, or proof that OS/game input was physically released. The
existing `tests/test_session.cpp` exercises two same-generation hosts,
cross-host denial, replay, terminal identity preservation and concurrent
owner-thread uniqueness. The existing offline trace runner continues to
use the same returned `release_all` command, no new event type, sender,
controller framework or gameplay mapping is introduced.

## Producer command admission versus lifecycle authority

The existing `RuntimeMailbox` is a bounded concurrent FIFO for four
ordinary proposal types: `set_rotation`, `set_attack`, `set_block`
and `attack_pulse`. A regular producer formerly could also enqueue
`release_all` or `world_changed`, impersonating an administrative
message within the owner's drained batch. It could also pass non-finite
rotation and arbitrary key-edge payloads without validation.

The maintained mailbox now admits only finite numeric values, 0/1 key
edges with zero secondary payload, and a zero-payload attack pulse.
`release_all`, `world_changed` and unknown enum values are refused
at the submission boundary; these belong to the existing owner-thread
`HostSession` release transaction and explicit
`RuntimeMailbox::world_changed()` lifecycle transition respectively.
Refusals do not enter the queue, consume capacity or advance sequence
numbers. Valid submissions preserve existing concurrent-producer FIFO
semantics. No new delivery mechanism or runtime activation is introduced.

The existing `runtime_models` regression exercises valid concurrent
producers alongside malformed and reserved commands, finite-value
admission, bounded queue and generation invariants. The existing
`session_models` verifies that a direct low-level producer cannot
forge an administrative command into an active host batch.
This closes the ordinary producer submission channel, not arbitrary
access to a deliberately exposed owner-only mailbox lifecycle method.
It is independent standalone C++ model correctness, not a game
authorization or proof of original commercial source behavior.

## Explicit HostSession world-generation ownership

The mailbox retains public low-level lifecycle methods for existing offline
model consumers. Previously, a caller could directly call
`host.mailbox().world_changed()` and `begin_world()` while the host had
**no pending release receipt**, then pass the mailbox's new generation
back to `HostSession::tick()`. Phase and observed-generation checks would
succeed even though the host had never retired the old controls and held
packet state or admitted the replacement world. A raw `begin_world()`
before `HostSession::start_world()` had the same ownership ambiguity.

`HostSession` now records the generation it itself admitted through
`start_world()`. Runtime ticks (configured and legacy), packet notices,
profile transactions, explicit world leave and rearm are refused if the
underlying mailbox's phase or generation was changed without that session's
transaction. A properly retired generation clears this active ownership
when the exclusive, process-local release receipt is created. The
existing acknowledgement and next `start_world()` then establish the new
admitted generation normally.

On a raw mailbox rotation, ordinary host methods fail closed; an explicit
`HostSession::shutdown()` can still emit a terminal release referring to
the **originally admitted generation**, clear held state and close the
session. If an external caller directly shuts down the low-level mailbox
without that terminal operation, the existing `HostSession` refuses a
later `attach()` instead of silently forgetting an unverified active
epoch. This is a conservative standalone contract, not an actual
hardware/game release confirmation or a prevention of arbitrary raw
low-level method calls.

The existing `session_models` executable now covers raw start, raw
world-change plus restart, active held-notice isolation, refused
profile/tick/packet/leave operations, exact terminal release generation,
normal reattachment after the owned terminal shutdown, and refusal to
reattach after an unowned raw shutdown. It reuses the established
`HostSession` and `RuntimeMailbox`, not another controller framework.

## Source-owner thread admission across the standalone host (R1286)

`HostSession` already owns a configured value-copy of the GUI's profile,
world generation, stateful independent motion/interaction policies, held
packet notices and exclusive release receipt. Its `RuntimeMailbox` is a
separate synchronized producer queue. Previously 15 source/event evaluators
read `configured_` before asking `RuntimeMailbox::on_owner_thread()` if
the caller was the actual host thread; `admitted_running_world()` similarly
read `admitted_world_generation_` first. The grouped event-0 path inspected
its local last-source sequence before delegating to an owner-checked helper.
These are non-atomic C++ fields and concurrent legitimate profile updates,
world change or shutdown could race the foreign reads even if the eventual
API result was a denied `std::nullopt`.

All affected native source-event, packet, grouped-movement and lifecycle
paths now reject foreign calls **before** touching host-owned state.
`queue_packet_notice()` checks ownership before stamping the current
mailbox epoch, and `attach()` denies off-owner reattachment whenever an
owner has already been claimed. The initial detached owner claim remains
an externally serialized host lifecycle operation; this patch does not add
another mutex or admission authority. Existing release acknowledgement,
world generation, profile persistence, packet policy and runtime mailbox
contracts remain unchanged.

The existing `session_models` test now races 1,024 foreign-thread rounds
covering 26 public source/profile/lifecycle entry points against the real
host owner's 128 accepted source ticks, eight profile changes with exclusive
release acknowledgements, epoch rearm and shutdown. Invalid foreign entry
must produce no host action or source-sequence advancement, and the owner
must keep operating in every new epoch. CI acceptance requires the actual
Linux/Windows Debug/Release and sanitizer runs for this exact commit.
This is independent first-party standalone C++ integrity, not a physical
Minecraft input effect, original-client source equivalence or any acceptance
of the historical 66-target roster.

## First owner attachment is an internally linearized transaction (R1287)

Before the first `HostSession::attach()`, there is no mailbox owner thread.
Although `RuntimeMailbox::attach_owner()` already serialized the actual
mailbox phase transition, two concurrent `HostSession::attach()` callers
could both observe `Detached` and inspect the same non-atomic session
release/profile state **before** the mailbox lock. The prior contract
required external serialization, which could not be inferred from the
standalone public API or enforced by the session itself.

The existing `HostSession` now owns a small, single-purpose mutex guarding
only the complete `attach()` transaction. The first caller claims the
existing mailbox owner; all other attach contenders observe the resulting
phase and are rejected *before* touching any mutable source/session state.
The original owner can reattach after an exact terminal release receipt is
separately acknowledged; an unverified raw shutdown or an off-owner call
cannot regain authority. All other source, policy and packet methods
remain bound to the same original owner thread, without acquiring this
mutex, adding a new dispatcher or weakening the producer queue boundary.

The existing `session_models` executable repeats 24 independent contests
of eight simultaneous threads (192 attach attempts). Each round requires
one winner, complete profile admission and source tick, terminal release,
exact acknowledgement, owner reattachment and a second verified close,
while every loser attempts its own forbidden reattachment/shutdown. This
is offline standalone C++ lifetime acceptance only, not a Minecraft
process attachment, physical keyboard/mouse admission, or authenticated
historical source parity.

## Persisted GUI Velocity -> canonical incoming packet owner (R1288)

Before this integration, the existing independent C++ `decide_velocity()`
policy and validated `ClientSettings.velocity` were supported by unit
models, native GUI toggle/slider binding and saved standalone profiles, but
`HostSession::evaluate_packet_event()` never consulted that policy. A
persisted, explicitly configured Velocity module was consequently inert at
the canonical host packet interface.

This batch reuses the **same** source packet owner, thread fence,
world-generation admission, monotonic incoming sequence, persisted
`ClientSettings`, existing `decide_velocity()` model, and explicit
release-before-rearm lifecycle as No Item Release and Ping Fix. A new
`ServerVelocity` kind carries one value-only local-player velocity
snapshot and a caller-supplied finite random unit sample. Admission
requires an incoming packet classification, exact world/player source,
independently asserted local-player target, coherent empty unrelated
packet metadata and finite vector/random values in their source ranges.
Non-velocity events may not carry any borrowed velocity metadata.

A valid source event returns a first-party policy decision. With Velocity
enabled and a passing chance, the model proposes scaled `Knockback`
components; a chance miss or disabled profile produces no proposal but
**still consumes** the incoming source sequence exactly once. A malformed
packet does not consume any source identity. Server keepalive observations
share the incoming sequence floor; outgoing events keep their independent
one. The already-established profile transaction resets both source
floors and requires an exact external release acknowledgment before a new
world can evaluate the changed configuration. No new packet interceptor,
random generator, module registry or competing controller is introduced.

`session_models` checks wrong-target, wrong-direction, foreign metadata,
non-finite sample, replay, chance miss, thread ownership, shared incoming
ordering, profile change, generation reset and disabled behavior.
`standalone_preview_application_models` exercises the **visible GUI
Velocity row**, its horizontal primary and source-matched Chance slider,
explicit disk Save, verified committed value snapshot, actual
`HostSession` admission, policy output, disable/release, and profile
reload through the alternate GDI frontend. Both are existing standalone
C++ executables; no original Minecraft process is launched.

**Limits:** The source owner must independently verify a genuine local
player and actual incoming velocity-packet identity before creating the
value snapshot. Neither the asserted local-player flag, the supplied
chance sample, the returned proposal nor a successful local test proves
physical packet interception, player velocity writes, game runtime parity
or the historical commercial 66-target implementation. Original Velocity
parity stays **BLOCKED** and module status stays **PARTIAL**. Exact-head
CI acceptance is required before recording the independent integration
as tested.
