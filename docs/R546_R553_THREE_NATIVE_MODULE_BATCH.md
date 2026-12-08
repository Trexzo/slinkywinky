# R546–R553: one three-native-module integration batch

This is **one optional GitHub batch**, not individual updates for a user to
install one by one. It extends an existing, source-matched runtime path.

- **R546**: second consent, Javaagent flag, exact R539 TEMP-only profile.
- **R547**: Java 8 source-session fence with replay, epoch, world/player,
  native decision and pre-consumption phase checks.
- **R548**: reuse existing R214 original `EntityPlayerSP.onLivingUpdate`
  ASM slowdown callback. No new input synthesis; native No Slow policy
  shares the real C++ Sprint/No Jump Delay owner.
- **R549**: actual vanilla GuiScreen No Slow ON/OFF callback and JNI ACK,
  separate from preview-only switches.
- **R550**: extend existing SHA-checked, isolated Forge launcher to select
  the new three-module profile while retaining its R539 two-module mode.
- **R551**: run profile/lease negative controls in Windows CTest.
- **R552**: document original-source and world-lifecycle limitations.
- **R553**: do not infer original 66-module parity from JNI/synthetic tests.

All three modules begin disabled in the triple mode. F8 opens the No Slow
GUI, F9 No Hit Delay, F10 No Jump Delay. The user must separately switch
each ON through the original screen and verify eventual OFF/retirement.

A user-controlled local launch requires **both**
`SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS=1` and
`SLINKYWINKY_R546_THREE_NATIVE_ACTIONS=1`, plus
`-R546TripleNativeModuleTrial` and
`-R546ExpectedJarSha256`. Launcher preflight remains disabled by default.
The reobfuscated JAR must be a reviewed build with a matching digest.
A new TEMP child named `slinkywinky-r539-independent-forge-<unique>`
is required, never a user's normal Minecraft profile.

**CI alone cannot prove** original physical input, correct in-game movement,
world transitions, live mouse actions, original injection or 66-module parity.
No game launch is performed on behalf of the user. PR #5 stays draft.

## R553.1 native control-key ownership

R539 originally registered F9 for both the read-only ForgePreview and
No Hit Delay. In the two- and three-module isolated native profiles,
the optional preview key moves to F12. The real native GUI controls
remain F8 (No Slow, three-module only), F9 (No Hit Delay) and
F10 (No Jump Delay). Normal read-only preview retains F9.

## R556–R560: one original GuiScreen for all three native modules

R556 introduces a live, owner-coherent **F7 combined native control menu**,
available ONLY inside the extra-consented R546 three-module TEMP profile.
It renders three independent authoritative JNI requested/active states,
using the native movement owner for No Jump Delay and No Slow, and the
separate C++ No Hit Delay owner for the third row.

- **F7** opens the combined native menu; F8/F9/F10 retain their existing
  individual source GUIs. Ordinary preview remains F9 and shared profiles
  use F12 for read-only preview to avoid the native No Hit Delay hotkey.
- **R557** each real vanilla `GuiScreen.actionPerformed` dispatches a
  single exact button identity, then rereads the same JNI owner for ACK;
  neither a painted row nor Java menu state independently grants control.
- **R558** source world, player, movement identity and generation are
  required to match on every draw/click. The No Hit Delay native owner
  is permitted to report generation 0 until its first real mouse event.
- **R559** a closed GUI permanently retires the per-menu action leases.
  Both owners stay separate and may continue receiving actual gameplay
  input after the user closes the screen.
- **R560** Java 8 source-negative controls and CI compile the same
  implementation and verify the source adapters still use independent
  JNI sessions. The old two-module profile remains unchanged.

**Important:** this is a genuine Forge `GuiScreen` surface, not proof of
the original standalone injected client's full GUI. All gameplay
effects still require independent in-world trials and original-runtime
comparison.

## R561: five native policy selections, two actual JNI owners

An additional Java 8 test uses the real C++ module managers (not Java
mocks) to select and evaluate **Sprint, No Jump Delay, No Slow, Anti Debuff,
and No Hit Delay** together. It verifies all four atomic
movement/effects JNI states, a fifth independent click owner,
independent disable and module re-entry, world epoch separation,
foreign-thread denial and retirement. This is native integration,
**not five live gameplay modules**; only the original isolated Forge
No Jump Delay, No Hit Delay and No Slow candidate actions are in the
R546 runtime profile. Native event18 inputs are source-shaped test values.

## R562: one read-only acceptance command

After one separately authorized local Forge run (not during ordinary CI),
the source-tree utility `tools/verify_r562_three_native_acceptance.py`
can check the entire isolated R546 session in one pass. Its inputs are
the direct TEMP child profile and the reviewed reobfuscated JAR SHA256.
It verifies the staged JAR bytes, both explicit consents in the launch
preflight, native DLL SHA witness, isolated local-world save presence,
real-source logging and R545/R553/R560 receipt/source contracts.

Example for an *existing* user-controlled profile only:

```powershell
python tools/verify_r562_three_native_acceptance.py --instance-root "$env:TEMP\slinkywinky-r539-independent-forge-EXACT_SUFFIX" --expected-jar-sha256 "ACTUAL_REVIEWED_64_HEX_SHA"
```

This does not launch a client, download or change game assets, nor
authenticate physical input. The output always sets
`physical_input_proven=false`,
`original_client_attested=false` and
`all_66_modules_reconstructed=false`.

**No intermediate user installation is necessary** to review this
GitHub PR; a live acceptance test should only happen after exact-head
CI succeeds.

## R563 two-axis field action and audit

The original JNI No Slow action can legitimately affect **strafe**
without altering the forward component. R563 verifies that both live
Minecraft movement fields match the JNI-owned proposed forward/strafe
values after the action, logs both before/after components, and
accepts one authentic changed axis while rejecting unchanged,
nonfinite, missing or out-of-range two-axis receipts. A pure
strafe-only user action no longer produces a false log-audit failure.
This is field integrity, not physical input attestation.

## R565–R568: isolate actual native DLL bytes

Only the opt-in R546 triple-module launcher stages the reviewed
`slinkywinky_jni.dll` into its fresh TEMP native directory. It compares
the staged and supplied SHA256 before launch and removes the external
JNI fallback search path for this mode, preserving all older modes.
The R562 evidence verifier independently hashes the actual staged DLL
and cross-checks the recorded native digest and staging flag. Missing,
swapped or forged native bytes are fail-closed in negative tests.
No native binaries are committed or executed by this source-only gate.

## R569–R573: five native policy rows, only three actionable

The F7 isolated Forge source menu now displays **all five existing
first-party JNI module policies**. No Jump Delay, No Hit Delay and No
Slow keep their independently controlled native buttons. **Sprint
and Anti Debuff are explicitly read-only native OFF rows**, not
functional gameplay controls. They use the actual native JNI source
state and refuse a world-epoch mismatch or unexpected activation.
This does not invent an authenticated original event18 source hook.
Java8 tests and mutation checks ensure the two dormant rows can
never silently gain click authority.

## R581–R583: same-world read-only renderer/effect source extension

The extra-consented three-action Forge TEMP session now **observes
additional original Minecraft 1.8.9 source state** without introducing
new gameplay actions: paired `FML RenderTick.START/END` reads of
`maxHurtTime`, and `FML PlayerTick.END` reads of real blindness
duration and both portal-distortion fields. The new Java 8 source
lease requires stable client thread, world/player identity, monotonic
render and player sequences, no nested/missing render phases, and finite
potion/portal values. It produces bounded eight-frame/eight-tick
read-only evidence and then retires itself.

**No Hurt Cam is not enabled here**, and the Forge player-tick
event is *not* falsely claimed to be Slinky's authenticated original
native event18. The R379 and R391 separate real-field development
trials remain unchanged. Actual standalone renderer/event dispatch
and settings parity are still outstanding.

## R585: correct source-event startup ordering

The real Forge client can produce `PlayerTick.END` before the first
paired `RenderTick.START/END` after a world loads. R585 makes the
read-only potion observer **ignore**, rather than abort, that early tick
until at least one valid render pair has bound the source fence. A
Java8 negative test proves a player receipt alone cannot establish
a renderer owner, while the static source contract refuses removing
this runtime-startup safeguard. No gameplay write is involved.

## R600–R610 consolidated acceptance

The R606 verifier replaces the need to manually inspect separate
R562, R553 and R574 reports: one command checks the strict TEMP
artifact/native byte identities, one 3-module GUI/native session and
the bounded read-only renderer, potion and world-input source receipts.
Its PASS is **not** original commercial-client behavior parity,
physical-input proof or a 66-module reconstruction. Every actual
gameplay module still needs an original-runtime independent signoff.

## R612–R629: one source-witness and real native Sprint integration batch

A compact 7-bit per-tick source mask is emitted by the 128-frame
world-input observer. The R600 auditor independently reconstructs
all reported counters and their FNV64 checksum, validates exact
32/64/96/128 prefix windows, and refuses forged or missing retirement
evidence. The mask is only movement/item-use/target-category/effects
flags, not raw player position or identity.

A **second genuine C++ JNI Sprint policy** receives actual Minecraft
`PlayerTick.END` movement, item-use, position and sprint-key-memory
observations for 128 client frames, on a separate read-only native owner.
The existing F7 three-action gameplay owner continues to hold Sprint OFF.
The R620 Java8 fence, R622 first-party JNI smoke, R626 adversarial
source audit, and R629 consolidated read-only Sprint receipts all run
from one GitHub CI gate. These are native-policy proposals, never a
physical-key or original-gameplay parity claim.

## R641–R650: isolated optional fourth source/action Sprint trial

The normal R546 trial **still starts three controllable modules and
two dormant native states**. An entirely separate `-R641FourthNativeSprintTrial`
launch switch additionally requires the environment consent
`SLINKYWINKY_R641_FOURTH_NATIVE_SPRINT_ACTION=1`, existing R539
and R546 consents, the exact SHA-reviewed Forge JAR and a fresh
dummy-account TEMP local singleplayer world. Without all those
conditions Sprint stays OFF in the gameplay-control owner.

Under that extra consent alone, F7 shows a fourth **Sprint** native
button. A genuine `GuiScreen.actionPerformed` mouse click is checked
by the same world/player/input owner lease, then sent to the real
first-party JNI module manager. Native requested/active readback
is mandatory. Only when real C++ Sprint produces a movement-phase
`proposeSetSprinting` decision will the Java8 guarded Minecraft
port call `setSprinting(true)`; it never forges a Sprint key,
movement vector, speed setting or packet. On disable it stops writing
rather than overwriting a possible vanilla/user-owned sprint state.
The original native injection/parity and complete 66 modules remain
**UNVERIFIED**. This mode is experimental and must not be used on a
production server.

## R655–R658: actual verifier and Java8 build-order repairs

Source code review found the older R565 one-pass verifier still read
preflight, stdout and stderr from outdated tuple indexes after the
staged JNI DLL was added. This would parse the **binary DLL as text**,
parse the preflight as game stdout, and misidentify stderr. R655 fixes
the exact 0=JAR, 1=DLL, 2=preflight, 3=stdout, 4=stderr slots and adds
binary-native and missing/abort log regression tests.

R657 fixes a separate actual **Windows Java8 compiler failure** in
the original-vanilla audit: `R622` and `R653` first-party JNI
smokes were included in the pure-Java prerequisite command before
`SprintObservationProbe` was compiled. They now compile in the same
later `javac` invocation as their JNI wrapper. The R658 source order
auditor and mutation tests ensure JNI consumers cannot migrate back to
the wrong compile stage.

R656 is an optional fourth-source acceptance CLI: it requires the
existing R606 staged JAR/DLL hashes, the real three native original
GUI/action log receipts, renderer/potion/world/Sprint read-only source
evidence, the 66-module ledger, **plus** the independently consented
fourth native F7 Sprint GUI ON/OFF ACK and at least one source-owned
`setSprinting(true)` effect. Passing is still **log consistency only**,
not physical-key proof or original standalone client parity.

## R665–R677: fifth native Anti Debuff local-world trial

In addition to the three original R546 native modules, a **separately
consented fifth native Anti Debuff** source is now available in the
local Forge-only experimental trial. This requires
`-R665FifthNativeAntiDebuffTrial` plus environment consent
`SLINKYWINKY_R665_FIFTH_NATIVE_ANTIDEBUFF_ACTION=1`; its consent
is independent of the fourth Sprint trial.

The real F7 `GuiScreen.actionPerformed` button acknowledges the
first-party JNI Anti Debuff module requested/active state. Only a
genuine, same-owner Forge `PlayerTick.END` source may feed real
blindness potion and nausea/portal observations into the native
`observeFourModules` policy. A Java8 `R666` action lease then
writes zero to the actual potion duration and portal fields through
the existing `ForgeAntiDebuffFieldPort`, only if the native policy
and distinct GUI/consent gates agree.

**Crucial limit:** `[18,1,...]` in the native policy is explicitly a
Forge `PlayerTick.END` *surrogate*, NOT proof that the original
standalone SlinkyWinky event18 hook was reconstructed. The actual
original event18 dispatcher remains `UNVERIFIED`. Existing three
module defaults are unchanged; Anti Debuff and Sprint both start OFF.
Tests cover the original Java8 fields (R666), the combined conditional
F7 GUI (R674), and the real C++ JNI native Anti Debuff decision driving
a disposable Java8 field port (R677). No CI test modifies Minecraft.

## R678–R688: strict fifth-gameplay field acceptance

The fifth source has its own one-command `R679` read-only acceptance
tool. It composes the prior R606/optional R656 reviewed JAR and
staged DLL evidence, actual three/four native GUI-action receipts,
the 128-tick world/Sprint/renderer/effects source timeline, and exact
fifth `GuiScreen.actionPerformed` JNI ON/OFF ACK. Both the actual
blindness-duration and portal-field write receipts and retirement
counters are checked against the same source generation and
strictly ordered GUI ownership. The original source event18 MUST
remain `UNVERIFIED`; the Forge-native experiment cannot promote
it to standalone client parity.

`R685` CI independently checks the actual JNI
`observeFourModules` and Forge field adapter wiring, the distinct
source consent, three-mode OFF state, no synthetic potion seeding,
one source action ingress, Java8 JNI dependency order, and
executable mutation tests for missing consent, missing native
readback, lost world/thread checks and false original-event proof.
All source and executable tests remain attached to draft PR #5,
with no release or interim user-side installation.
