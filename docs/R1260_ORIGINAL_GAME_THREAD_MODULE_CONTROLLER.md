# R1260 — Original 1.8.9 shared game-thread module controller

This introduces a practical **single-hook source-owner controller** in
the original standalone Java8 injectable. The original-game SHA-pinned
`ave.s()V` callback admits one finite (36000 ticks) lease for No Jump
Delay and Sprint. It does NOT install a second game hook.

The operator explicitly chooses
`--original-module-hotkeys=36000` and supplies the existing original
No Jump Delay SOURCE/ACTION consent, original Sprint ACTION consent and
the additional `SLINKYWINKY_ORIGINAL_CONTROLLER=1`. The shipped
`slinkywinky_no_jump_delay.ps1 -HotkeyController` enables these flags
only for the current invocation. All modes remain OFF by default.

Original 1.8.9 LWJGL 2 keyboard state, read only on the game's own
tick (without consuming events), operates the following:

- **F7**: toggle source-pinned original `pr.bn:I` No Jump Delay.
- **F9**: toggle authenticated `pk.d(Z)V` original Sprint.
- **F8**: stop the entire finite original game-tick session and restore
  the original `ave.s()` bytecode using existing source checks.

Both modules START OFF. Each key must first be OBSERVED RELEASED and
then pressed before its first edge is accepted. Holding a key during
the initial attach cannot enable an action or stop the session. A
toggled-off module performs no further field writes; however, the
original singleton, world, player, GUI and source ownership are
independently checked every tick even with both modules off.

Changes print a receipt on the original authenticated source thread:
`R1260_ORIGINAL_MODULE_CONTROLLER_APPLIED`, indicating the two
module states and source tick. These receipts are diagnostic, NOT
proof of physical input or exact original historical client parity.

Test `r1260_java8_original_hotkey_controller` executes the actual
ASM-weaved game callback using disposable Java8 original name classes.
It checks held-key rejection, F7/F9 independent toggles, no idle
writes, repeated-key suppression, F8 termination, invalid world and
keyboard faults. A fast independent Java8 source workflow also runs
the exact same fixture, separate from the full Windows CMake/CTest
and signed single ZIP build.

**Unfinished:** the original Slinky ClickGUI surface and native C++
module controller are not yet wired to these authenticated Java
source actions; No Hurt Cam has a separate renderer-owner hook.
The global instrumentation exclusion intentionally prevents running
competing hooks simultaneously. This is not a 66-module client.
