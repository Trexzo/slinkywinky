# R751–R765 — a second genuinely controlled Forge-world module candidate

This GitHub-only batch adds a **manual F4 GuiScreen activation path** to
the already-existing first-party R297 C++ Chest ESP draw plan and R303
Forge 1.8.9 world-last OpenGL diagnostic renderer.

This is source research and a bounded test integration—not a verified
reconstruction of the original commercial SlinkyWinky ClickGUI or
its native event-0/render module dispatch.

## Real game source

The R751 mode is OFF unless *all* of the following hold:

- Independent property `-Dslinkywinky.r751ChestEspGuiTrial=true`.
- Environment consent `SLINKYWINKY_R751_CHEST_GUI=1`.
- The original R303 local-only profile is independently admitted:
  `r303ChestRenderProbe`, `r303ChestLocalWorldTest`,
  `r300EspReadOnlyProbe`, `r301NativeEspReadOnlyProbe`,
  source-specific R303 TEMP child gameDir, and dummy `R303Offline`.
- No R304/R305 simultaneous entity or source-phase render profiles,
  no active gameplay-action profile, and no multiplayer.
- The exact first-party C++ JNI observer has already produced a real
  R300→R301 world/player/generation/tick receipt on the client thread.

Only then may F4 open a genuine Minecraft 1.8.9
`ForgeR752ChestEspGuiScreen`. Opening it does not draw or activate
other modules. A user must click the actual `GuiButton(752)` for the
source gate to admit a draw lease. Dismissal leaves it off.

## Finite render lease and cleanup

`R751ChestEspGuiLease` binds the real world/player objects, native
world/player tokens, generation and minimum source tick. Every actual
`RenderWorldLastEvent` must match that exact source and closed-GUI,
singleplayer/client-thread context *before* querying the existing
C++ `nativeChestPlan`.

The existing `ForgeChestEspDebugRenderer.draw(plan)` performs the
actual GL lines with its saved GL attribute/matrix stacks. Only a
successful native plan and completed draw grant a one-frame receipt.
The 64th draw retires the GUI lease and stops the native preview.
World swap, player change, stale native tick, invalid plan, JNI
failure or interrupted GL callback closes the source rather than
rearming it. There are no game-field/key/packet writes.

The native plans' coordinates, source block IDs and 0.5-scale geometry
are real R297 proposals; the colors/lines are intentionally
**diagnostic** and are not an original renderer-style claim.

## Executable tests

- R758 Java 8 test: one exact vanilla screen and independently
  consented button, 64 successful frames; refuses changed world/player,
  changed source tokens or epoch, stale ticks, GUI open, multiplayer,
  invalid plan and incomplete GL submission, missing END and foreign
  thread.
- R760 Java 8 test: 4,096 independent draw leases—2,048 completed
  and 2,048 interrupted on owner/world transitions.
- R762: the existing R301 JNI CTest now builds real C++ Chest draw
  plans and passes 64 actual native plans through the GUI lease; GL
  pixels are *not* drawn by this headless Java/C++ integration test.
- R765: dedicated source mutation, Java8, real C++ JNI Actions
  workflow; the existing Forge 1.8.9 JAR build compiles the actual
  in-game menu and render handler.

**A successful JAR build or Java8/JNI CTest alone is not proof
that a human clicked F4 or a chest appeared on screen.** A real
isolated Minecraft world containing a chest and independent visual
acceptance remain necessary.

## Remaining original-client work

The actual commercial client GUI, native module activation state,
original event-0 source priority, original wireframe colors/filled
geometry and persistent in-game Chest ESP behavior remain unverified.
This does not mark the 66-module reconstruction complete. Draft PR
#5 remains unmerged; the ordinary client remains unchanged.
