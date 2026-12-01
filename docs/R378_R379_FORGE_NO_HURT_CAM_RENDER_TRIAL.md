# R378–R379 — source-phase No Hurt Cam on an isolated real Forge render boundary

**Branch:** PR #2 (draft, separate from PR #1). **Gameplay status:**
candidate local-world field action trial, **not** authenticated original
injected Slinky runtime functionality.

## What was newly established

The archived user-provided `OpenSlinky-main.zip` source
`SlinkyClient/src/main/java/dev/slinky/module/render/NoHurtCamModule.java`
uses `applyPreRender` to hold `EntityLivingBase.maxHurtTime =
Integer.MAX_VALUE`, with first-value preservation, safe replacement on
external nonsentinel updates, and restoration only on disable/world unload
or player replacement. This is Java-reference source behavior; the
decrypted native module has no ordinary event-slot subscription and its
exact private render hook is still unidentified.

The genuine Forge FML Minecraft patch places
`FMLCommonHandler.onRenderTickStart` **immediately before**
`EntityRenderer.updateCameraAndRender`, and `onRenderTickEnd` immediately
after the renderer:
https://github.com/MinecraftForge/FML/blob/master/patches/minecraft/net/minecraft/client/Minecraft.java.patch
(The 1.8.9 ForgeGradle dependency is
`1.8.9-11.15.1.2318-1.8.9`.) This is a more appropriate, source-attributed
camera phase than PlayerTick.END or an overlay post-render event.

## R378: executable owner phase contract

`java/dev/slinkywinky/NoHurtCamRenderLease.java` owns the R374 field
actions across the FML render START/END phase pair. In contrast to an
artificial per-frame restore, it holds the saved sentinel across END
until real selection disable, a world transition or the trial's bounded
end, just as the archived Java implementation does.

- Requires explicit render-source admission, bounded frame count, exact
  thread and player/world identity, and a restoration-only old-player
  lease supplied before any writes.
- On a world switch, restores the old player **before** touching the new
  player. Failed restoration leaves the old lease intact and never
  writes to the next player.
- On a missing END, safely unwinds the previous frame before another
  START. On an externally overwritten nonsentinel value, the owner
  preserves that value rather than inventing a restoration.
- A render-source error or shutdown can close the saved old-player
  field lease without falsely reporting successful cleanup.

`tests/java/dev/slinkywinky/NoHurtCamRenderLeaseSmoke.java` exercises
actual object field mutations using disposable source-shaped Ports,
including the start/end sequence, bounded restore, world transition,
wrong identity/permissions, lost END, failed old restore and wrong thread.
`tests/run_r378_no_hurt_cam_render_phase.cmake` registers it in the
regular JNI Java8 CTest matrix.

## R379: compiled actual Forge 1.8.9 render event trial

`experimental/forge189/src/main/java/dev/slinkywinky/forge/
ForgeNoHurtCamRenderTrial.java` is a real `RenderTickEvent` listener.
`ForgePreview.initialize` registers it **only** when the JVM has:
`-Dslinkywinky.r379NoHurtCamForgeTrial=true`.

It also requires **all** of:

- A direct child of the system TEMP directory named
  `slinkywinky-r379-independent-forge-<suffix>`.
- Dummy offline username `R379Offline`.
- Minecraft's exact client thread and a **singleplayer integrated**
  client world; the trial refuses a multiplayer/server world.
- A finite six-render-frame acceptance window and a restoration-only
  previous-player Port, not a general module toggle.

After 30 main-menu client ticks, the opt-in trial creates a local flat
creative world; the six subsequent render START events write/read back
the sentinel on the real `EntityPlayerSP`. At render END #6, the owner
restores the original field and retires. A world disappearance closes
the old lease, including when its active Port has become stale.

The runtime's expected receipts are:

- `R379_NO_HURT_CAM_TEMP_GATE_PASS`
- `R379_LOCAL_WORLD_REQUESTED`
- `R380_REAL_FORGE_RENDER_START_FIELD_APPLIED`
- `R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=<original> modulePacketWrites=0`

These receipts are *runtime expectations*, **not proof** of an executed
real in-world game trial unless observed from a standalone Forge process.

The Forge 1.8.9 JDK8 CI now compiles and packages the new field owner and
event listener, and refuses default activation in the ordinary preview.

## R379 independent installed-Forge launcher

`tools/run_r207_independent_forge_loader.ps1` now has mutually exclusive
`-R379NoHurtCamTrial` and `-R379ExpectedJarSha256 <64 hex>` flags.
It reuses the already proven isolated R207 loader: checks Java8, exact
installed vanilla/Forge assets, a **fresh** TEMP-only game directory,
JAR integrity, and launches an offline dummy session without copying
Minecraft saves, credentials or other mods. The R379 mode selects its own
dummy identity and exactly one opt-in Java system property. Older pinned
R207–R307 modes and their known hashes remain unchanged.

**Do not launch without a reviewed current reobfuscated Forge JAR and
independently verified SHA256.** The expected hash is deliberately
required at invocation, not invented or prefilled in source.

## R380: after-render readback and independent receipt validation

The original R379 trial checked the MAX sentinel at render START and the
owner lease's closed status after six END events. That was **insufficient
evidence** that the actual vanilla camera renderer observed MAX or that
the player's field was restored to its prior value.

`ForgeNoHurtCamRenderTrial` now:

- Reads the **same Minecraft player field immediately after vanilla
  rendering** on *each* of the six RenderTickEvent.END callbacks; all six
  must still be `Integer.MAX_VALUE`.
- Captures the most recent nonsentinel pre-render field value as the
  expected restoration baseline (including a competing real field update).
- After the sixth END closes the bounded owner lease, checks the real
  player's `maxHurtTime` equals that baseline, that the owner has no
  pending restore, and that START and verified END counts both equal six.
- Refuses a pre-owned MAX sentinel during the initial trial, so another
  component's field lease is not misattributed to No Hurt Cam. A failed
  post-render readback goes through fail-closed restoration.

New verified source receipt (only after the actual game callback runs):

`R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=N modulePacketWrites=0`

`tools/verify_r380_no_hurt_cam_receipts.ps1` is read-only and requires
the exact 64-hex reviewed JAR digest, staged JAR fingerprint, a direct
TEMP-only R379 instance, the R379 preflight opt-in and four unique,
correctly ordered actual log receipts. Missing/duplicate/reordered
markers, failed field restoration and wrong staged JAR are rejected.
`tests/test_r380_receipt_validator.ps1` and the separate Windows
PowerShell 5.1 workflow exercise **synthetic parser fixtures only**,
including negative controls; these are not presented as a live game run.

**The actual R379/R380 isolated Minecraft process has not been run
by GitHub CI**. A Forge JAR build and Java8 unit tests cannot substitute
for the isolated runtime receipts. Camera *visual* fidelity also remains
unproven without an actual hurt animation/camera comparison.

## Acceptance and remaining fidelity gaps

For source acceptance, require CTest
`r378_java8_no_hurt_cam_render_phase_source_lease` and the current
ForgeGradle 2.1 / JDK8 workflow to pass at their exact commit. An actual
live R379 acceptance additionally requires capturing the four receipts
from the isolated TEMP Minecraft runtime, confirming no unclean
`maxHurtTime` lease, and disposal of the test process.

**Still missing:** independently authenticated native Slinky render-hook
placement, production injected-client lifecycle, ClickGUI activation,
module settings parity, visual camera comparison on actual damage
animation, and multiplayer acceptance. This trial is not represented as
a complete No Hurt Cam module.
