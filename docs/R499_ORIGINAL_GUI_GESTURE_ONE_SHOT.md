# R499 — one-shot owner-fenced first-party GUI candidate receipt

R498 added owner-thread-only A/B mouse candidate pairing inside the
dormant original-name Java 8 GuiScreen subclass. Merely exposing
`Receipt.lastStartX/lastEndX` could allow a future downstream
module adapter to replay the same value snapshot as multiple clicks.

R499 adds a bounded, one-shot **primitive-only** `Candidate`:
`id`, `button`, `startX/startY` and `endX/endY`.
The original owner-thread session issues a monotonically increasing
positive ID only when its exact first-party callback A/B candidates
pair successfully. The session permits at most one pending candidate.

`takeCandidate(owner,exactScreen)` requires the same thread, the
same exact source screen, and the same original world/player epoch,
consuming the pending receipt before returning the primitive copy.
A second take cannot claim the same event. A subsequent A press
invalidates a previously unconsumed completed candidate, and focus/ESC
cancellation clears pending output. A stale player, world or successor
screen revokes the whole lease. Sequence overflow fails closed.

A Java 8 source-shaped regression exercises positive primitive values,
unique IDs, replay denial, foreign thread refusal without stealing,
new press supersession, focus cancellation and player replacement.
It does not load or transform the original Minecraft JAR.

**Not a native module request:** Only a separately authenticated
original Minecraft instance, current painted GL11 menu, source-verified
hit, and native module-owner sequence/world epoch can authorize the
existing C++ `GuiModuleControlHandoff`. There is no JNI invocation,
no module mutation, no physical-input claim and no production
activation in this milestone.
