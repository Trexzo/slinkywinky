# R1083–R1089 — original standalone Minecraft 1.8.9 No Hit Delay source port

**Implemented:** a new strictly read-only vanilla source port and separate
source/Java 8 acceptance lane on draft PR #5. **Not yet accepted** until
exact-head CI completes. This is a material shift away from relying only on
the experimental Forge `MouseInputEvent` vehicle.

## Source-matched owner

Minecraft 1.8.9 original obfuscated runtime:
- `Minecraft ave.ag:I` — `field_71429_W` / `leftClickCounter`.
- `ave.s()V` — original game tick (candidate hook source only).
- `ave.aw()V` — original `clickMouse` method (candidate action callback).
- `ave.A()Lave;` — singleton getter.
- `ave.f:Lbdb;` — WorldClient owner.
- `ave.h:Lbew;` — local player.
- `ave.m:Laxu;` — active GuiScreen.

The SHA-1 and length-pinned Mojang 1.8.9 static audit now validates
all required original class owner/field/method shapes; synthetic
negative controls reject missing/renamed/wrong-type fields, wrong
world and click owners, and an invalid singleton. Nothing downloads,
exports or redistributes game bytes in the Java 8 source-port CI.

The new `OriginalVanillaClickCounter189Port` binds to the original
classloader **only after independent original-source and original-
thread preflight**. The bind and every read require exact singleton,
world/player identity, no GUI, owner thread, a nonnegative bounded
cooldown and no prior retirement. GUI opening, world/player replacement,
bad value or foreign thread never refreshes an old source lease.
The diagnostic can return at most 128 source values. It cannot change
`ave.ag`, synthesize a physical click, send network data, select a
native module or install an agent hook.

The Windows standalone instrument agent JAR build includes this source
port. The synthetic Java 8 test subclasses and fake original-name
`ave/bdb/bew/axu` classes are never packaged. The new
`r1083-original-vanilla-click-counter.yml` workflow compiles and
executes the real first-party source code against those disposable
classes and denies unrelated classloaders, foreign threads, GUI epochs,
world/player swaps, excessive samples and invalid field values.
The separate pre-existing original-JAR audit verifies authentic
Mojang mapping metadata when its CI run passes.

## Critical remaining No Hit Delay steps

1. Recover and authenticate the *real original* click event ownership:
   differentiate one genuine source-accepted primary mouse press
   from an arbitrary call to `ave.aw` or `ave.s`; account for GUI
   ownership, focus loss and Minecraft's normal cooldown semantics.
2. Connect that source to the existing first-party R536
   `NoHitDelayController` C++ JNI owner with monotonically
   increasing source sequence and native generation ACK.
3. Build a **separate** positive, explicitly consented original-runtime
   field writer that clears only `ave.ag` after exact native authority,
   readbacks 0, and never modifies a changed world or competing writer.
4. Verify actual original vanilla 1.8.9 physical input in-world,
   disable/re-enable, GUI input suppression, screen transitions,
   world rejoin, teardown and exact game-class bytecode restoration.
5. Match original Slinky settings, callbacks and observable behavior
   against authenticated historical reference evidence.

R1083–R1089 fulfills **none** of those future positive gameplay gates.
An isolated fixture PASS must not be presented as a completed original
No Hit Delay module. No previously green Forge profile changes.

**100% standalone reconstruction remains blocked:** the complete 66
original modules, authoritative original ClickGUI and native event
dispatcher, persistent runtime configuration, original-input parity
and integrated original-client end-to-end acceptance remain open.

## R1090–R1093: original click return callback readback (explicit source mode)

The existing SHA-pinned vanilla `ave.aw()V` normal-return ASM
callback and R362 native event-15 source observation are now the
single original click source for an **additional opted-in read-only
cooldown diagnostic**. No second hook is invented. A new exact
operator-only Attach option,
`--original-click-counter-readonly-r1090`, maps to
`minecraft-original-click-counter-readonly-r1090` and *additionally*
requires `SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY=1`, along with
existing independent experimental-hook, original source, and
original-click consents. Synthetic Attach targets remain denied.

The same original-client game tick binds
`OriginalVanillaClickCounter189Port` after existing R362 C++ JNI
source observation accepts the owner, with valid world/player and
no GUI. An admitted R362 normal click return invokes the existing
source event-15 JNI receipt and then performs a read of real
`ave.ag:I` on that game thread, emitting a primitive-only
first-read witness. Changing the original world/player or opening a
GUI refuses further source reads. The reader retires before source
release and old-class bytecode restoration. This optional diagnostic
is bounded to the existing **20-tick** window; extended/continuous
trials are rejected. The ordinary R362/R366 and Forge modes are
unchanged.

`tests/test_r1090_original_click_callback_source.py` and the
separate `r1090-original-click-return-cooldown-jni.yml` workflow
reject missing operator consent, synthetic source mode, wrong hook,
missing field read, nonmatching source epoch, owner-thread bypass,
field writes, missing teardown and fabricated input-parity claims.

**Acceptance distinction:** GitHub Python source gates and Java
instrument compilation are not a target-JVM runtime receipt. Until a
separate authorized original vanilla JVM produces a genuine
`R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS` followed by
clean JNI owner release and original bytecode restoration, the
new integration must remain **ORIGINAL_RUNTIME_UNVERIFIED**. A
normal-return call to `ave.aw` does not independently prove a
physical mouse press or original Slinky event14 behavior. No C++
NoHitDelay action JNI has been enabled; gameplay writes remain ZERO.

## R1095–R1096: live source-owner continuity even without a click

The optional source-accepted R1090 mode now independently reads the
same `ave.ag:I` field on **every native-accepted original game tick**,
not only after positive `ave.aw()V` normal returns. It uses the same
short-lived R1083 reader; a new game world/player, GUI, changed singleton,
foreign client thread, negative/unbounded cooldown or exhausted sample
budget invalidates the diagnostic before another click is counted.
On every eligible tick and every observed original click return the
primitive-only source sequence must increase. This prevents a world
transition without an additional click from carrying the old source
port into a false clean summary. Both tick and return reads are
separately counted. The extra source mutation tests require the real
same-tick read path, not a local fake or test-only observer.

The full original native event14/NoHitDelay action remains **OFF**.
The new mode has no original in-world runtime receipt until a separate
opted-in actual vanilla 1.8.9 operator test can be run and verified.

## R1100–R1108: independent target-log acceptance and post-restore witness

A new executable `tests/r1100_original_click_runtime_receipts.py`
parses only **fresh, bounded, exact full lines** from target JVM
stdout passed explicitly as `--target-stdout PATH`. It never launches
Minecraft, attaches to a process, downloads a JAR or mutates a field.

The 14 ordered target lines begin with existing real JNI preflight
and class retransformation and must include:
- actual native session open; bound original `ave.ag:I` reader;
- admitted `ave.aw()V` native event15 click plus first source
  cooldown value in the integer range 0–10,000;
- a consistent positive primitive-only source click count, at
  least one original owner tick and an equal event15-native count;
- source retirement, `OBSERVATION_RELEASE_PASS`, JNI close,
  exactly 20 original Minecraft client-thread callbacks;
- pinned Mojang `ave` SHA-256 restoration and cleanup confirmation;
- **R1105 final receipt printed only by the cleanup worker**, after
  restoration was actually confirmed and the immutable captured
  original-source/JNI counters matched.

R1101/R1107 create artificial diagnostic logs solely for negative
tests; they reject missing/reordered/duplicate stages, conflicting
success messages, a stale/unclosed JNI session, mismatch between
native E15/source receipts, a counterfeit Mojang SHA, a partially
completed 20-tick session, invalid observed cooldown, or a marker
for real physical hardware control when none was observed.
R1108 scopes adversarial tests to the actual cleanup condition:
no native closure, missing original click, incomplete native tick
processing or early/fabricated final receipt can pass.

**Crucial limit:** a *structurally valid log* is not authentic proof
of a real original JVM, since text can be forged. It must come
from an independently verified isolated original Minecraft 1.8.9
process with exact PID/JAR/hash and user-initiated read-only consent.
CI synthetic fixtures are explicitly labeled `UNVERIFIED_BY_PARSER_ALONE`.
Even a genuine R1105 live original-JVM receipt would establish only
native **read-only cooldown observation**, not physical mouse
provenance, C++ No Hit Delay event14 activation, a game field write
or completion of any original Slinky gameplay module.

## R1110–R1112: complete executable-to-source admission route

A source audit found the actual Windows standalone loader
`src/windows_loader.cpp` omitted the new
`--original-click-counter-readonly-r1090` option, despite the
Java 8 Attach helper understanding it. R1110 registers the
**single exact operator option** in the existing native
`source_option` category. That already-existing code path requires
the instrumentation JAR, Java 8 Attach helper and first-party native
JNI DLL before invoking Java: no source/agent bypass and no additional
scan of arbitrary game processes.

The Java Attach helper still requires the three existing independent
experimental native/source/click consent environment variables,
plus `SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY=1`.
The original game agent still refuses sessions longer than the
20-tick default in this new mode. The full route is now:
explicit native loader option → exact Java helper option →
`minecraft-original-click-counter-readonly-r1090` →
SHA-pinned source diagnostics → original tick + `ave.aw` →
`ave.ag` primitive-only read → native event15 receipt →
JNI closure → exact class restoration → conditional R1105 witness.

R1111 makes the full launcher/Java/agent chain part of adversarial
source tests and R1112 reruns those tests on native loader edits.
The original native gameplay controller remains OFF.

**Unverified:** an actual independently attributed target-JVM R1105
receipt from a real in-world original Minecraft 1.8.9 process,
genuine physical click provenance, the original No Hit Delay
C++ event14 action, original ClickGUI control, and all 66-module
fidelity. Compilation/test workflow jobs are separate from
original-client end-to-end acceptance.

## R1114–R1121: separate original 1.8.9 No Hit Delay field action

The next stage is an actual **transaction implementation**, not
another `getInt`-only reader. The Java8 production-source class
`OriginalVanillaNoHitDelay189FieldTrial` knows the original
obfuscated `ave.ag:I` field and can perform a guarded
`counterField.setInt(game,0)` followed by an independent
`counterField.getInt(game)` zero readback. Its constructor accepts
only an explicit isolated-trial flag and pinned original-name
class/field/method shapes; the exact game singleton, world,
player and absent GUI are independently rechecked immediately
before each write. Cross-thread writes and stale world/player/
singleton generations are rejected.

Every positive source-shaped trial additionally requires:
- an explicit isolated trial and a separately alleged genuine primary
  attack press in a local singleplayer world;
- a first-party-native R536 decision **shape** with requested,
  active, admitted and clear-counter true, swing-arm false;
- identical positive source/native generation, strictly rising
  source event sequence and a positive, exact-match prewrite
  cooldown value;
- a bounded per-owner limit of **8** same-generation actions,
  with the trial permanently retired on a denied write.

The real first-party C++ JNI NoHitDelayController remains tested
separately by the existing R536 suite; the new Java8 synthetic
positive fixture passes **simulated** native-decision flags, not
a real C++ JNI event14 receipt. It runs both on Linux CI with
`javac -source 8 -target 8` and inside the Windows
`SLINKYWINKY_BUILD_ATTACH=ON` standalone build through a
separate CTest named `r1119_original_vanilla_nohit_dormant_field_trial`.
Fake `ave/bdb/bew/axu` classes live only in isolated test
output and are excluded from released agent/Attach helper JARs.

**Most important isolation rule:** no Java production entrypoint,
original native callback, Windows loader option or GUI can
construct or call the writer. It is included in the future
standalone agent Java 8 source/JAR but remains **unreachable
from production control flow**. The test rejects any accidental
production reference, forged native owner, stale epoch,
mouse/GUI/multiplayer ambiguity, foreign thread, changed source
field, JNI denial, replay or >8 writes.

This is NOT a successful original game field mutation. No
original Minecraft process was launched or modified by this
synthetic trial. It is not safe to activate until authenticated
actual original physical input, native R536 event14 ACK,
user-authorized game session and full rollback/teardown are
independently proven and connected.

## R1123–R1126: REAL native C++ JNI decision → fake obfuscated game field

The new `R1123NativeOriginalNoHitDelayRoundTripSmoke` connects the
existing first-party, independently compiled C++
`NoHitDelayController` via **actual**
`R536NoHitDelayNative` JNI to the newly implemented Java8
`OriginalVanillaNoHitDelay189FieldTrial` original-name
`ave.ag:I` action. It runs in a wholly disposable test JVM with
fake `ave/bdb/bew/axu` classes, no Mojang game process or
original client JAR. The fake source event claims a left click;
this does **not** authenticate hardware input.

The positive fixture requires the real C++ JNI owner to start OFF,
independently ACK its enable request, return an admitted mode0
clear-counter proposal, and then checks a real `setInt(0)`
plus exact zero readback on the synthetic obfuscated game object.
It separately tests a no-click decision, selective-mode miss/swing
decision, native disable, new-native-world/old-field mismatch,
replayed native input and native-handle closure. C++ decisions,
not a new Java policy mirror, produce every allow/deny proposal.

The exact Windows x64 standalone CTest
`r1124_java8_real_cpp_jni_fake_original_nohit_field`
uses the built `slinkywinky_jni` DLL and Java 8 source classes.
The isolated Linux workflow additionally compiles the same actual
Java JNI wrapper and synthetic test, but **does not execute C++
JNI**, which requires the Windows CTest. R1125 mutation tests pin
the real C++ exported function and the CMake JNI library path.
Nothing changes the user’s installation or the native owner’s
source-event ABI.

This proves no original client input or source-current state.
**Current hard block:** the genuine standalone `ave.aw()V`
return and verified original mouse `Mouse.next` chain are not
yet authenticated together as a pressed primary input gesture
with the R536 event14 decision; original game-world field
mutation, user-controlled native GUI activation and historical
commercial parity remain unverified. The new field writer
remains unreachable in production and remains disabled.
