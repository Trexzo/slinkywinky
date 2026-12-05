# R467 — original Java 8 source → disabled native Sprint owner

**Architecture milestone, NOT gameplay parity or a Sprint enable feature.**

R466 bound the actual `ObservedState.Frame` Sprint-known/sprinting values to
an owner-thread-only native source receipt after the existing zero-action
JNI ObservationLedger accepts a tick. R467 gives that accepted receipt to
the repository's **existing `SprintObservationPreview`/ModuleExecutionBridge
native module manager**, on the same thread, world generation and sequential
native observation tick.

Critical default safeguard: the historical `SprintObservationPreview`
constructor selects Sprint by default. R467's original-game adapter immediately
requests Sprint OFF before observing any tick. This adapter exposes no
selection/configuration method to Java or to ClickGUI. It verifies all
modules' execution proposals are absent, the native Sprint control state is
`requested_enabled=false` and `active_in_world=false`, and the owner's
accepted tick/gen/world state matches the R466 source ledger. Unknown GUI,
movement, item-use and key-source state cannot silently become an effective
policy input. A contradiction or replay permanently retires the adapter.

The source and native control state are read together in
`nativeReadOriginalSprintOwner`: seven primitive longs (source tick,
generation, world ready, sprint known, sprint observed, requested off,
active off). The existing five-long `nativeReadOriginalSprintSource` API
remains unchanged for compatibility. Java prints a distinct R467 receipt
on first tick and source generation change.

The game-thread JNI close retires the native module manager and R466 source
ledger before discarding the context. A failed owner teardown prevents a
false clean-close success.

Tests: add pure C++ R467 source/gen/replay/world-loss/foreign-thread
negative controls and require three separate R467 disabled-owner receipts
in the real disposable Java 8 Attach smoke. No actual Minecraft game
session is started in CI. The R48 supervised vanilla attach evidence
remains about observation only.

**Further work:** obtain source-authenticated original GUI input, forward
movement and item-use context and owner-granted enable/disable requests.
Prove a single module's in-game effect, no stale callbacks and restoration
on disable/leave/unload. Do not equate this disabled owner bridge with one
working reconstructed Sprint module or a fully playable standalone client.
