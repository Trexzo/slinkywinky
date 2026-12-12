# R534 — real Minecraft GuiScreen → genuine native No Jump Delay ACK → field-action owner

## Motivation

R533 established a separately opted-in Forge 1.8.9 No Jump Delay
JNI-to-`jumpTicks` gameplay integration candidate with a manual F10
native state toggle. This next milestone joins the **same native
JNI owner and the same game field-action path** to a real
Minecraft-owned interactive GuiScreen, rather than a scripted
mouse test or demo-only preview state.

## Strict isolation

Both settings must be present:

- `-Dslinkywinky.r533NaturalJumpTrial=true`
- `-Dslinkywinky.r534NaturalJumpGui=true`

The independent R533 permission still requires
`SLINKYWINKY_R533_LOCAL_ACTIONS=1`, the dummy identity
`R533Offline`, an explicitly created local singleplayer
world, and a distinct empty game directory under
`%TEMP%/slinkywinky-r533-independent-forge-*`.

Without these conditions, ordinary Forge preview behaves
as before. This feature does not attach to any running
original Minecraft process and does not claim release-ready
native injection.

## One genuine Minecraft GUI request

1. A user presses **F10** after the native player/world owner has
   produced the matching generation. Instead of directly changing
   the selection (R533), the trial opens a newly created
   `ForgeR534JumpControlScreen` via Minecraft's
   `Minecraft.displayGuiScreen`.
2. The real vanilla `GuiScreen.initGui` creates one
   `GuiButton` for `No Jump Delay`. It displays state
   obtained from the *same* `SprintObservationProbe.moduleState`,
   never a locally invented enabled flag.
3. The user's ordinary **physical mouse click** is dispatched by
   Minecraft's `GuiScreen.actionPerformed` (not by a scripted
   fixture), which calls the R533 module-owner method.
4. `R534JumpGuiRequestGate` validates the exact current screen,
   source world, player, movement object, owner thread, native
   generation and pre-click module state, and grants only one
   pending request.
5. The R533 native owner calls `setModuleEnabled("No Jump Delay",
   !before.requestedEnabled)` and performs an **independent
   readback**. Only a genuinely changed native requested state,
   without impossible active/unrequested values or a stale
   generation, acknowledges the GUI request.
6. The next local `PlayerTickEvent.END` source frame still
   runs the *existing* R533 JNI `observeModules` and
   `OwnedModuleActions` field action through
   `ForgeModuleActionPort`. The open GUI itself never
   grants action permission; the R533 lease blocks action
   while any GUI is open.
7. Escape closes and retires the GUI receipt. A stale
   screen cannot click or acknowledge after world/session change.

The GUI does not call `setSprinting`, change keys or transmit
packets. No mouse hook or original class patch is added.

## Test gates

- `r534_java8_natural_jump_gui_native_ack`: executable Java 8
  test using the identical R534 request/ACK identity fence.
  Tests two genuine-toggle-shaped ACK cycles, duplicate/foreign
  callbacks, stale generation, wrong player/world/input,
  impossible native states, unsolicited/stale ACK,
  close/replay and cross-thread refusal.
- The independent actual Forge 1.8.9 build must compile
  `ForgeR534JumpControlScreen` and verify that both the
  screen and gate classes are in the test JAR.
- The earlier R533 owner-fence, native JNI and broader CI
  tests remain required.

## Acceptance that remains outstanding

The full in-world scenario still needs an **explicit live
run** with dummy identity and a freshly isolated Forge
singleplayer profile, performed on a user-authorized
Minecraft JVM:

- Open local world, press F10, click No Jump Delay ON.
- Escape, hold ordinary Space and observe source-owned
  repeated hopping and cooldown writes.
- Return to the GUI, toggle OFF and verify vanilla
  jump cooldown and no further owner writes.
- Verify world exit, GUI closing, failed native JNI,
  stale screen, and classloader/session cleanup.

**CI source/Java8 success is not a physical GUI click or
in-world module acceptance.** The original standalone
client/overlay is different from the Forge test vehicle,
and the remaining registered SlinkyWinky modules are not
fully reconstructed. PR #5 remains draft.
