# R1196–R1204 — prepare the separately owned original GuiScreen mouse values

## Why another method is necessary

R1187 identified two distinct original Minecraft 1.8.9 bytecode
owners: `ave.s()V` polls `org.lwjgl.input.Mouse.next()Z`, and the
original `axu.k()V` GuiScreen handler reads the event button/state
primitives. The existing R1152 original-game weaver only observes
values actually called within `ave.s()V`. Seeing a button/state
reader in `axu.k()V` does not retroactively grant the game-tick
weaver visibility of that primitive.

R1196 adds a **separate, unmounted** Java 8 ASM5 adapter for
`axu.k()V`. It copies the *already-returned* original
`getEventButton()I` and `getEventButtonState()Z` values via
one `DUP` each, preserving the original values and call order. It
never invokes a second Mouse poll and never changes gameplay fields.

## Verification included in this batch

- R1199 Java8 ASM5 bytecode fixture executes a synthetic original-shaped
  `axu` transformation. It verifies the complete original LWJGL
  call sequence is unchanged, exactly two observer calls appear only
  in `k()V`, and both original stack values remain usable.
- Adversarial negative tests reject wrong method/signature,
  extra or missing callsite copies, an altered original button source,
  missing source audit, absent Windows CTest, absent Linux execution
  and an unreviewed activation in `InstrumentationProbe`.
- CMake compiles the new adapter into both existing Java8 agent build
  inputs but **does not call it from the agent**. A Windows Java8 CTest
  and the R1130 Linux Java8/ASM5 source workflow execute the fixture.
- The module coverage matrix explicitly identifies this as
  *pre-integration evidence*, not a functional original module.

## The remaining real-game gate

Original `axu.k()V` is a GUI input handler, not proof of physical
left-click attack authority in a no-GUI game world. A future live
two-class subscriber requires an independent SHA-pinned loaded
`axu` admission, compatible game-thread event ownership, precise
GUI/world gating, and restoration of **both** original class
transformations. The current agent's R1187 refusal remains in place.
No two-class live hook or No Hit Delay cooldown writer is enabled.

CI source/compile acceptance is pending. PR #5 stays **DRAFT**,
and 66 original module parity remains **INCOMPLETE**. No local
installation is required.

## R1205–R1218 integration status

The adapter is no longer *universally unmounted*: R1205 integrates it
**only** into a separately authorized, finite, read-only two-class
original-source trial. R1211 rejects callbacks until both exact
classes are admitted. It remains disabled during normal gameplay,
and does not establish physical input authority or No Hit Delay action.

The R1170 source-contract audit now requires both `beginTick` and
`next` to clear the queued getter state; this resolves a duplicated
reset mutation-test blind spot without changing runtime behavior.
