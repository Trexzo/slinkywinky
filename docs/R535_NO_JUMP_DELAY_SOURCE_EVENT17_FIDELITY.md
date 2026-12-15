# R535 — restore source-faithful No Jump Delay event-17 cooldown semantics

The recovered, first-party
`reference_compat/include/slinkywinky/no_jump_delay_controller.hpp`
specifies one unambiguous original candidate behavior: on an admitted
in-game event-17 update, No Jump Delay proposes `jumpTicks=0`
**regardless of whether the jump key is currently pressed**.

R533 initially required `jumpKeyDown=true` before invoking the
actual Minecraft field writer in its isolated Forge 1.8.9 trial.
That added an undocumented gameplay behavior mismatch: after
releasing Space, the local action was suspended even though the
native event-17 source module still requested cooldown clearing.

R535 removes that **extra action restriction** from
`R533NaturalJumpLease.admit`. It does NOT remove these mandatory
conditions:

- Exact current player, world and `MovementInput` identities
- Same owning Java8 game thread and client-side singleplayer
- Closed GUI; no stale screen/gameplay action
- Matching, nonzero world generation and JNI native owner generation
- Actual native module requested, active, admitted and world-ready
- Native No Jump Delay decision with `hasJumpTicks=true`
  and an exactly zero cooldown proposal
- Clean retirement on disable, old-world reuse, owner failure or
  session closure

The ordinary `keyBindJump.isKeyDown()` reading is still passed as
read-only evidence to the hop observer, which resets its
consecutive-held-Space hop count when the user releases the key.
It is **not** used to synthesize key presses or to authorize
a native cooldown field write. No change is made to
`OwnedModuleActions` or `ForgeModuleActionPort`: the only possible
game write remains `jumpTicks=0` in the admitted isolated profile.

`r533_java8_natural_jump_action_owner_fence` now explicitly
requires a valid JNI-owned action to be **admitted with Space
released**, and retains every existing negative case for false
native authority, GUI-open state, world changes, invalid JNI
generation, foreign thread and closed session.

R535 also adds both Java 8 source/test paths to the exact
original GUI/owner CI workflow filters so editing the new
action policy cannot silently bypass its regression suite.

This narrows an actual reference-semantic discrepancy; it
does **not** establish original-client equivalence. The
R533/R534 native in-world effect and actual physical
GuiScreen click must still be observed in an isolated
Minecraft 1.8.9 JVM. All 66 modules remain unverified
for complete original gameplay parity; draft PR #5 stays
unmerged.
