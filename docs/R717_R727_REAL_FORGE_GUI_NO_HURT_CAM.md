# R717–R727 — bounded No Hurt Cam action from a genuine Forge 1.8.9 GuiScreen

**GitHub-only experimental reconstruction.** This is an independently
gated sixth in-game source-action candidate, **not** a sixth native
module in the original commercial dispatcher. The existing original
renderer R478/R482 proof is separate. This does not complete the
66-module target or alter the default injector.

## Exact local user source

The R717 path is completely disabled unless the operator chooses all of:

- `-Dslinkywinky.r717NoHurtCamGuiTrial=true`
- `SLINKYWINKY_R717_NO_HURT_GUI=1`
- Minecraft dummy session username `R717Offline`
- Canonical gameDir an immediate child of JVM TEMP, named
  `slinkywinky-r717-independent-forge-<unique>`.
- A genuine integrated **singleplayer** world on the client thread.

The R379 automatic, isolated six-frame No Hurt Cam test is mutually
exclusive with R717 because both change the same `maxHurtTime` field.
Ordinary ForgePreview initialization remains read-only. This trial
does not start a world, inject keys, send packets, access multiplayer,
attach to a live commercial client or enable permanent module flags.

## Runtime lifecycle

1. Player manually presses **F6** while in their local world. It only
   opens `ForgeR717NoHurtCamGuiScreen`; opening the GUI does not write.
2. Player clicks the actual `GuiButton(717)`. A genuine
   `GuiScreen.actionPerformed` with the original screen and world/player
   identity calls `R717NoHurtCamGuiAdmission.arm`. The GUI closes.
3. At `FML RenderTickEvent.START`, a real
   `ForgeNoHurtCamFieldPort` reads `EntityLivingBase.maxHurtTime`.
   `NoHurtCamRenderLease` preserves its first nonsentinel baseline and
   applies `Integer.MAX_VALUE` before the camera renderer.
4. At `FML RenderTickEvent.END`, the *same* live player must still
   expose MAX. The exact START/END pair is confirmed.
5. On the eighth verified END, `NoHurtCamRenderLease.close()` restores
   the original old-player value through its saved restoration-only Port.
   A negative/unknown restoration is not counted as success.
6. World/player/input change, newly opened GUI, vanished END, another
   field writer, wrong thread, or incomplete restoration terminates the
   action. The old player's cleanup capability is retained while the
   transaction is in progress. No further action is rearmed automatically.

`R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS` is printed only
after eight real Forge pairs AND old-field restoration. Synthetic Java
tests cannot emit this game-runtime receipt.

## Verification boundaries

- `R720NoHurtCamGuiAdmissionSmoke`: Java8 finite GUI/phase/identity
  gate on disposable sources.
- `R721NoHurtCamGuiFieldTransactionSmoke`: actual
  `NoHurtCamFieldActions` + `NoHurtCamRenderLease` on an isolated
  field Port; verifies nine total writes (eight MAX + one restore),
  world-loss cleanup and non-overwriting of another field writer.
- The **existing** `Experimental Forge 1.8.9 JAR build` CI workflow
  compiles the new genuine Forge GUI and event-subscriber code.
- New R727 Actions source gate tests require genuine `GuiScreen`
  callbacks, `RenderTickEvent.START/END`, the reversible old-player
  field Port, independent TEMP+environment opt in, and refusal to
  promote commercial-renderer parity.
- R733 adds a separate GitHub Actions-only integrated Minecraft 1.8.9
  runClient acceptance trial. It invokes the actual GuiScreen callback
  with a CI-simulated click, **not** a physical human click, and cannot
  certify the commercial Slinky renderer. A dedicated real-client
  workflow must pass before Forge runtime restoration is accepted.
  The original manual F6 path also remains independently unverified.

### Current reconstruction gaps

Original SlinkyWinky native event source registration, original GUI
activation, original JNI owner mapping, persistent gameplay behavior
and most of the remaining 66 modules are **not verified** here.
The work specifically improves a bounded **real Forge** game-field
integration, not original-client 100% parity.
