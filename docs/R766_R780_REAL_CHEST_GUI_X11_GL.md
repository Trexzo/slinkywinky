# R766–R780: real integrated Minecraft Chest GUI, nonempty R297 JNI GL

**GitHub-only, draft PR #5.** Builds on the separately consented R751
F4 Chest ESP diagnostic GUI and R303 genuine Forge RenderWorldLastEvent
native draw path. This is a material source-to-screen integration
candidate, NOT proof of the commercial original SlinkyWinky renderer.

## Independent CI-only Minecraft 1.8.9 test

The R766 test is completely unavailable in normal profiles. It needs
all of the following: GitHub Actions environment, explicit
`SLINKYWINKY_R751_CHEST_GUI=1`, exclusive
`-Pr766ChestEspGuiX11Ci` ForgeGradle property, a real same-commit
`build-r766/libslinkywinky_jni.so`, the distinct dummy
`R303Offline` game identity, and a fresh `slinkywinky-r303-independent-
forge-R766CI` directory directly beneath the canonical JVM TEMP.

That Gradle profile explicitly enables the already-independent R300,
R301, R303 and R751 read-only/source-gated settings. It cannot coexist
with R381/R386/R391/R733/R738 test profiles. Ordinary user-F4 and
non-CI ForgePreview behavior do not change.

An integrated singleplayer flat world is started by the original R303
source path, not by a mock. On the *real integrated server thread*, the
R766 fixture calls `WorldServer.setBlockState(..., Blocks.chest)`
**once** in loaded terrain close to the test player. **This is one
deliberate CI-fixture world write**; it is not issued by the Chest ESP
module or by any ordinary game profile.

The live Forge R300 client world sampler must subsequently receive
that chest as an actual tile entity, and actual first-party R297 C++
JNI must return `chestRows>0`. It records the
`R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY` receipt only after
that native result. Neither an empty native plan nor a fabricated
Java-only chest fixture satisfies the real-client acceptance.

Under a private Xvfb display, `xdotool` focuses the actual LWJGL 2
Minecraft window and sends X11 **F4 key down/up** followed by one
**X11 mouse click** at the centered real Minecraft button.

**These are automated X11 events, not verified physical human input.**
The input traverses the actual Minecraft KeyBinding and
`GuiScreen.actionPerformed` callbacks; no direct programmatic
callback helper is used here.

The R751 source gate permits at most 64
`RenderWorldLastEvent` frames. Every frame queries the actual R297
C++ `ChestPlan`, rejects zero draw rows, sends the plan through
`ForgeChestEspDebugRenderer.draw` GL11 and then acknowledges the
frame. The 64th receipt retires the native observer. The CI-only
client prints `R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS`
with nonzero row count and shuts down.

The shell receipt checker additionally requires positive
`latestRows`, ordered server-placement/native-JNI/GUI/render
receipts, and rejects any abort, missing provenance, or pretend
physical/original-client parity claim.

## Independent acceptance and limitations

R780 adds a dedicated GitHub Actions workflow for source mutation
tests and the above real integrated client, with same-head C++ JNI
compilation and software GL. R765's separate native JNI plan test
covers 64 real C++ plans without GL; the new R780 pipeline is the
first attempt to prove a nonempty **real game** rendering path.

Running the test does **not** establish that original SlinkyWinky
uses the same event priority, hotkey, GL colors, filled-box algorithm,
screen positions or persistent native module state. It does not
assert that pixels are actually visible in a captured screenshot:
successful GL11 submission is not pixel-level parity.

The 66-module reconstruction remains incomplete. **Exact-head
R780 real-client CI must pass before any gameplay acceptance claim.**
The original live client is not modified or merged.
