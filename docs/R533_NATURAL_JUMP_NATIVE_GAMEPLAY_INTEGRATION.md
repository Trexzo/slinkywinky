# R533 — natural No Jump Delay: first-party native action path in isolated Forge 1.8.9

## Why this milestone

R526–R532 improved original Minecraft 1.8.9 input admission, but
did not add another functional game module. R533 switches to a real
**module-specific action candidate** using the pre-existing source
No Jump Delay native owner, `SprintObservationProbe` JNI interface,
`OwnedModuleActions` transaction and 1.8.9 `ForgeModuleActionPort`.

The new `ForgeR533NaturalJumpTrial` is registered only with
`-Dslinkywinky.r533NaturalJumpTrial=true`, and demands both the
independent operator environment consent
`SLINKYWINKY_R533_LOCAL_ACTIONS=1` and an exact isolated gameDir
under `%TEMP%\slinkywinky-r533-independent-forge-*`.
It requires the dummy Minecraft session username `R533Offline`.
The admission rejects default user profiles. The action callback
additionally requires a real local client player, Forge remote
WorldClient, integrated singleplayer server and the actual
Minecraft client thread.

## Actual module path

The trial creates a genuine `SprintObservationProbe` JNI module
owner. Its initial No Jump Delay, No Slow and Sprint states are
forced OFF, and No Jump Delay must read back OFF before any action
phase. The operator presses **F10** while in their local test world
to request the native No Jump Delay module ON or OFF; a real
`moduleState("No Jump Delay")` readback is mandatory.

On each real client-side `PlayerTickEvent.END`, the trial:

1. Samples the current world/player, existing Minecraft
   `MovementInput`, actual game `jumpTicks` field, native
   module state and ordinary `keyBindJump.isKeyDown()` state.
2. Invokes the existing JNI `observeModules` event-model
   with the real local-player context and monotonic source epoch.
3. Requires JNI `ModuleDecision` admission and **both**
   native `requestedEnabled` and `activeInWorld` states.
4. Uses the independent `R533NaturalJumpLease` to enforce
   unchanged player/world/input identities, current generation,
   singleplayer, closed GUI, valid native jumpTicks proposal
   and owning client thread. The jump key is observed for hop
   evidence only; R535 restores the recovered native event-17
   semantics of clearing cooldown even while Space is released.
5. Applies the existing `OwnedModuleActions` action
   through the existing real 1.8.9
   `ForgeModuleActionPort`. The only possible Minecraft
   field write is `jumpTicks=0`; no movement float, key,
   mouse, packet or Sprint state is changed by the action.

Turning the module off, opening a screen or losing the
local world revokes action admission. Releasing Space resets
only the held-key hop counter, not native cooldown action admission. An owner
mismatch or exception retires the trial without restarting.
World identity changes increment the generation and reset any
in-progress held-key hop receipt.

The trial also observes the client's ordinary `onGround`
transitions, positive upward `motionY` and uninterrupted
jump-key state, counting hops but never synthesizing them.
When at least two consecutive airborne transitions occur
during the same held-key sequence, with at least one actual
native-authorized cooldown write, it prints:

`R533_NATURAL_JUMP_LOCAL_REPEATED_HOPS_OBSERVED`

This marker is **evidence to review**, not automatic
commercial client parity or authenticated physical input.

## Build and regression

- `r533_java8_natural_jump_action_owner_fence` exercises the
  actual pure Java 8 `R533NaturalJumpLease` with valid
  native snapshot shapes and negative cases: missing world,
  multiplayer, foreign thread, open GUI, released-Space
  admission parity, denied/unrequested/disabled JNI state, wrong
  generation, altered input/player/world, source replay,
  nonzero jump proposal and closed session.
- The `forge189.yml` workflow must build the real new
  Forge class and check that it is packaged, not just
  compile the independent owner test.
- No CI test currently drives a real physical jump key
  in an actual running Forge client.

## Explicit local acceptance (not executed automatically)

Only in a new, empty, operator-owned isolated Forge 1.8.9
gameDir with username `R533Offline`, Java 8, a compatible
`slinkywinky_jni` native library and the two independent
R533 opt-in settings:

1. Open a newly created **local singleplayer** world.
2. Press F10 once to enable the **native** module; confirm
   `R533_NATIVE_JUMP_TOGGLE_ACK requested=1`.
3. Hold the regular Space jump key on a safe flat surface.
   Observe `R533_NATURAL_JUMP_HELD_KEY_HOP` and repeated
   held-key hops with actual field writes.
4. Press F10 again to disable; verify no further
   cooldown writes are made by this trial, and compare
   natural vanilla cooldown intervals.
5. Open a GUI, release Space, exit the world and stop
   the isolated client; inspect the error and retirement
   receipts and confirm the original key state was not
   synthesized or held.

This game play acceptance must run independently on a
user-authorized Minecraft 1.8.9 JVM before marking the
module's in-world path PASS. It is not safe to infer that
from CI compilation or a scripted fixture.

## Reconstruction limits

This adds a concrete native-owner-to-gameplay-field path
for **one** controlled module in an opt-in Forge test
environment. It is not the final original-jar standalone
injected client, does not authenticate physical keyboard
source, does not prove original Slinky callback parity,
and does not activate or complete the other registered
modules. Draft PR #5 remains unmerged; the 66-module
reconstruction remains unfinished.
