# R986–R1012: real Minecraft 1.8.9 F6/Twitch collision, reversible binding lease, coverage-accounting recovery

Continuation of SlinkyWinky's **draft** PR #5. This batch is a
real-game integration repair and an inventory contract repair;
it does **not** claim reconstructed parity for all original modules.

## Actual CI evidence at previous head `ca2a30e3`

Exact-head GitHub Actions completed **32 successful workflows and
3 failed**. Important successful first-party game results:

- **R875 Item ESP** (`48221701364`) passed real Minecraft 1.8.9,
  verified 722 official HTTPS assets, integrated singleplayer server
  spawned a 3-diamond dropped item, real first-party R298 native C++
  JNI produced a positive ItemDraw row, independently verified
  **quantity=3**, then completed **64 nonempty actual GL** frames
  with `glError=0`. It does not validate original count-label font,
  source event-18 timing or commercial overlay pixels.
- **R780 Chest ESP** (`48221701372`) passed the real singleplayer
  chest fixture, R297 native C++ JNI positive chest row, automated
  X11 F4 hotkey, genuine vanilla Forge GUI button callback and
  64 nonempty GL frames. Original overlay/pixel parity unverified.
- **R733 No Hurt Cam** passed eight actual Forge render START/END
  field transactions with old-value restoration, but its GUI
  action was CI-simulated rather than genuine X11 input.

The three failures were:

1. **R750 real X11 F6** (`48221701783`) started Minecraft, reached
   the integrated world, focused the LWJGL 2 X11 window, and
   delivered three genuine automated F6 attempts; however,
   the registered R717 No Hurt Cam `KeyBinding.isPressed()`
   did not receive the key. The R958 native input diagnostics show
   `focus=1`, then `focus=0` and
   `gui=GuiStreamUnavailable` immediately after the F6 input.
   The game did receive the key; **Minecraft 1.8.9 itself binds F6
   to the now-obsolete Twitch stream start/stop shortcut**.
   Repeating OS input or changing world-focus coordinates cannot
   solve the application key conflict.
2. **Pinned OpenSlinky source reference audit** (`48221701818`)
   failed only when `audit_module_coverage.py` found a native
   controller row with no `Offline ` status prefix.
3. **Offline C++ core** (`48221701393`) failed its R258 coverage
   consistency check for the same matrix status drift across
   platforms. The native C++ JNI smoke and sanitizer jobs passed.
   This was not a native gameplay regression.

## R990 real F6 conflict removal — only in a disposable CI world

The existing R717 experimental Forge class retains its real F6
`KeyBinding`, genuine X11 OS input, protected GUI action and eight
render-pair restoration gate. Under the already independently
consented `R738_OS_INPUT_CI` branch *only*:

1. Require the exact vanilla Minecraft
   `mc.gameSettings.keyBindStreamStartStop` binding to equal
   `Keyboard.KEY_F6`.
2. Save that binding's original key code in the CI class instance.
3. Temporarily call `setKeyCode(Keyboard.KEY_NONE)` on **the
   vanilla Twitch binding only** and
   `KeyBinding.resetKeyBindingArrayAndHash()`, then register
   the unchanged No Hurt Cam F6 key.
4. Emit a distinct exact game receipt stating F6 was released
   without calling `GameSettings.saveOptions`.
5. **Before** claiming the successful eighth render frame, require
   exact original `maxHurtTime` restoration and restore the
   stock F6 binding and key hash. On an exception, perform the same
   F6 restoration after the existing player-field lease cleanup.
   An unexpected third-party stream-key writer fails closed.
6. Treat any reappearance of the vanilla
   `GuiStreamUnavailable` screen as a failed test, not successful
   No Hurt Cam input.

The temporary profile exists only in a fresh dummy game directory
under the CI runner's JVM TEMP. Neither normal users, the R733
programmatic GUI test, nor the ordinary manual F6 profile has its
vanilla key remapped by this change. A separate manual-profile
binding-conflict fix may be necessary in later fidelity work; it
has **not** been validated here.

`tools/run_r738_x11_input.sh` now requires genuine, chronologically
ordered release, OS F6, vanilla Forge GUI click callback, vanilla
stream-key **restoration**, eight render pairs and acceptance. Its
embedded receipt checker rejects another streaming overlay, missing
release or restore, an unexpected original F6 key or synthetic
GUI activation.

## R1000–R1012 controller inventory and regression gates

The source inventory has **67 candidate native rows and 68 recovered
Java identifiers**, according to the preexisting R258 audit; these
numbers are not evidence that that many original gameplay modules
are active. Three matrix rows
`chest_esp`, `item_esp` and `no_hurt_cam` now retain their
required `Offline C++ controller +` source-status prefix while
clearly identifying the separately verified real-game Forge/JNI
integration milestones. The native controller remains distinct
from the commercial registered module.

The new R1010 tests run the original R258 coverage verifier, assert
the three independent real-game statuses, reject lost
`Offline ` source inventory prefixes and false claims of all-66
completion. The R1012 source tests enforce the actual in-memory
vanilla streaming key release and fail-path restoration, and refuse
persistent game-setting writes or manufactured input.

R750's source CI now runs the R1012 mutation tests. The R985
fast source/receipt workflow additionally runs R258, R1010 and
R1012 alongside all previous F6 and native Item ESP evidence tests.
The F6 real Minecraft runtime must still pass independently on
the **new exact commit**.

## Not yet accepted

R990 genuine F6 through the vanilla streaming conflict is pending
real Minecraft 1.8.9 CI verification, including all eight
`RenderTick.START/END` receipts and previous `maxHurtTime`
restoration. No original commercial No Hurt Cam output or
persistent standalone native injection has been validated.
The original 66-module reconstruction remains incomplete;
PR #5 stays **draft and unmerged**. No user-side installation.
