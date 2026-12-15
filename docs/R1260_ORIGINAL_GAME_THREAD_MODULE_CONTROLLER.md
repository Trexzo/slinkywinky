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

## R1261–R1262 source-state integrity and diagnostic correction

The controller now reads both F7/F9 key states and verifies the exact
original world, player, GUI and inherited jump-cooldown epoch **before**
it commits either module toggle. A failed key read or world transition
cannot leave a phantom ON state in the retired source owner. The
read-only preflight also runs when both modules are OFF. The F8 emergency
stop remains first-priority and is not dependent on the other key reads.

Source quarantine prints a short exception-class receipt; it does not
publish player identifiers or a stack trace. End-of-session diagnostics
now distinguish a correctly idle or Sprint-only controller from the
older forced requirement for at least one jump write. Zero actions do
not represent a gameplay-parity success, and original runtime acceptance
still requires independent original-client evidence.

The extended Java 8 ASM fixture covers invalid-world F7, atomic
keyboard failure and F8 precedence. CI source guards pin the input
preflight ahead of both module transitions. This remains a limited
two-module original source candidate, not full 66-module reconstruction.

## R1263–R1264 original dual-action preflight and terminal state

When both No Jump Delay and Sprint may act on the same original game
tick, the controller now calculates the pending Sprint toggle without
committing it, binds the original Sprint action port, and validates its
world/player/GUI identity, movement input and item-use/sprinting source
**before** allowing the Jump cooldown field to be written. The same
ordering also applies to the older R1250 combined mode.

This closes a functional partial-write case: an invalid Sprint source
(e.g. NaN movement) must not leave the Jump field cleared on that tick.
A Jump-only session remains independent of Sprint input validity while
Sprint is OFF. When a session retires, both controller-selected module
states are explicitly reset to OFF. Tests cover simultaneous enable,
already-active source corruption, Jump-only independence and the R1250
combined path. Source-policy tests require the executable Java preflight
to occur before either Java action.

The second action still performs its own source check immediately before
writing: this is source-thread preflight, **not an atomic transaction
across independently mutable Minecraft fields**. Native module-owner
acknowledgement and final commercial-client parity remain unverified.
