# R946–R985 — two genuine Minecraft ESP paths verified; F6 input recovery and native quantity acceptance

This is one consolidated GitHub-only continuation of SlinkyWinky
draft PR #5, not a local-user installation or a 66-module fidelity claim.

## Exact-head real-game evidence: R945 = f308e066

At the previous commit, GitHub Actions completed **33 of 34 workflows
successfully**, with one remaining R750 real-X11 F6 failure.

**R875 — actual Item ESP has passed.** Run `48220026018`, both jobs
successful. The official Minecraft 1.8 asset preloader fetched and
SHA-1 verified all 722 referenced objects (114,708,537 declared
bytes). An actual Minecraft 1.8.9 singleplayer world spawned a real
3-diamond `EntityItem` on the integrated server, R300 sampled the
entity, first-party R298 C++ JNI produced one Item ESP row, and
`ForgeEntityEspDebugRenderer` rendered 64 non-empty actual
`RenderWorldLast` GL frames. The final game receipt was
`R875_REAL_MINECRAFT_189_ITEM_ESP_NONEMPTY_JNI_GL_PASS
nativeItemRows=1 drawnItemRows=1 glError=0
originalRenderer=UNVERIFIED`. This is real source-to-JNI-to-GL
evidence, not commercial pixel or count-label fidelity.

**R780 — actual Chest ESP also passed.** Run `48220026026`, both jobs
successful. An integrated-server chest fixture generated a positive
R297 native C++ JNI chest row. The real Minecraft X11 window received
automated F4, opened the actual R752 Forge `GuiScreen`, acknowledged
the OS-generated GUI button click, completed 64 non-empty GL frames
and cleanly exited. The exact acceptance recorded
`R780_REAL_MINECRAFT_189_CHEST_GUI_NONEMPTY_GL_PASS
nativeR297=1 clientChestRows=1 automatedX11Input=1
manualInputVerified=0 pixelParity=UNVERIFIED
originalClient=UNVERIFIED`.

**R733** remains accepted with eight real Forge
`RenderTick.START/END` No Hurt Cam field transactions and precise
restoration, although its GUI action was programmatic CI rather
than OS input. **R750/R738** was the sole failed job on this exact
head: it created the world, focused the LWJGL 2 Minecraft window,
sent OS F6, but the game did not emit the registered
`R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED` receipt.

None of these accepted Forge tests establish the original commercial
SlinkyWinky draw colors/pixels, 66 original module activations or
persistent standalone native injector lifecycle.

## R950/R951 — real X11 F6 in-world focus and bounded retries

The independently consented `R738` OS-input driver, and **only
that driver**, now uses one automated XTEST left click in the real
Minecraft 1.8.9 world to request `inGameHasFocus`. This click is
deliberately separated from the later left click on the real vanilla
`GuiScreen` button.

The driver then makes at most three actual X11 F6
keydown/hold/keyup attempts. It stops retrying as soon as the Java
game emits its exact `KeyBinding.isPressed` receipt and refuses
missing hotkeys, counterfeit receipts, wrong click order or stale
world state. No direct Java `KeyBinding.onTick` or
`GuiScreen.actionPerformed` action is generated. These are
automated OS events, not human interaction.

The R780 Chest F4 route remains unchanged with its separately
verified single automated right focus click followed by one GUI
left click. R842, R850 and R750 executable/mutation tests now
distinguish the F6 two-click source from Chest's already accepted
right-focus + left-GUI order.

## R950/R958 — official assets and independent render-key telemetry

The existing SHA-1-pinned official Minecraft 1.8 HTTPS asset helper
has a second, separately consented `--profile r738` path that
requires `GITHUB_ACTIONS=true`,
`SLINKYWINKY_R717_NO_HURT_GUI=1`, the canonical ForgeGradle asset
cache and all existing object digest/size bounds. It cannot reuse
`SLINKYWINKY_R861_ITEM_CI` to authorize No Hurt Cam. The R750
real-client job prefetches assets before starting its Forge test,
as R875 previously did successfully.

The independent real Forge `RenderTick.END` source now prints
bounded raw LWJGL F6 status, focus, keyboard presence, world/GUI
state and renderer-frame count **without modifying the key binding
or any Minecraft world/field**. This diagnoses whether missing
hotkeys are input focus, raw OS delivery or Java event admission.
The full R717 eight-frame restoration rules are unchanged.

## R965 — first-party native Item ESP quantity, not merely item count

The original-source R298 native controller has item count-merging
semantics. The R875 integrated-server fixture contains one genuine
three-diamond stack. Previously the real CI only required one
positive native item **row** and 64 accepted GL frames. R965 now
requires a real native `ItemDraw.quantity=3` on the first positive
world render frame. The game emits
`R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS` only after verifying the
actual `EspNativeReadOnlyPreview.EntityPlan.items` list, item
count, C++-supplied quantity and identity. The real R875 driver
and executable negative-receipt tests reject wrong quantities,
mocked Java counts and false original-text claims. Original
Minecraft item label text, font, event-18 scheduling and camera
billboard fidelity remain incomplete.

## Test coverage and remaining work

R985 executes the actual R750, R842, R850, R872, R875, R927 and
R940 source/integrity contracts in a fast source-only workflow.
The R750 and R875 real Minecraft workflows run independently
for exact-commit acceptance; neither source tests nor mocked
logs may substitute for genuine world/JNI/GL receipts.

The R950 F6 route and R965 quantity upgrade are **not yet
accepted on this new commit**. User/peer game launch defaults remain
untouched, draft PR #5 remains unmerged, and original 66-module
reconstruction plus original renderer parity are outstanding.
