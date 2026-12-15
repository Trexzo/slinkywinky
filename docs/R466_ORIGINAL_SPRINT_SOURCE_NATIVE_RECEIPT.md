# R466 — original tick / native Sprint source observation boundary

PR #5, following R465 13/13 success. This is **one architectural native
source-input gate**, not a completed module or a new attack/movement capability.

The already admitted Java 8 Instrumentation `onGameTick` sampler passes its
actual read-only `ObservedState.Frame.sprintKnown` and `.sprinting` values
inside the existing `nativeObserveFrame` JNI call, not as a second JNI call.

The existing native zero-action `ObservationLedger` must first accept the
game-thread frame. Only then can `OriginalSprintSourceLedger` accept a
sequence-matched, generation-scoped primitive receipt. The source ledger
denies replay, skipped ticks, reversed world generation, sprinting without
known status, or a known sprint bit without both world and player. A native
owner-thread-only readback must match the just-observed Java source values.
The native observation closes and revokes both original and Sprint receipt
sessions; a foreign thread cannot publish, read or revoke.

The test-only named-class `AttachTarget` intentionally lacks a validated
original Minecraft 1.8.9 Sprint field/method. Its successful receipt has
`known=0`, not a fabricated disabled/false game state. Pure C++ regression
tests separately exercise known true, known false and transitions.

This receipt does not select, activate or even evaluate native Sprint policy,
does not use the reconstructed GUI, and writes no input/movement/packets.
It is source evidence needed **before** an authoritative native module
state can be connected to the standalone game-thread lifecycle.

**Acceptance gates**: compile native JNI on Windows, pass CTest and the
disposable Java 8 three-session attachment smoke with three R466 receipts;
then, separately, verify `known=1` from the exact original-game Java 8
`pk.aw()Z` mapping in supervised vanilla runtime. Real-game activation and
original behavior parity are still outstanding.
