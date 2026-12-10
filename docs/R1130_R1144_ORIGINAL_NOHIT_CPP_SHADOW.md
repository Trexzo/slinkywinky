# R1130–R1144 — first-party No Hit Delay C++ JNI proposal on original client callback

**Source integration, not real-game acceptance.** The original vanilla
Minecraft 1.8.9 executable still requires independently obtained,
user-authorized live game process receipts. A synthetic Java8 JVM, a unit
test and a green GitHub workflow do not establish original physical mouse
input, actual standalone gameplay, module parity or ClickGUI enablement.

## Scope of the new route

The pre-existing first-party `NoHitDelayController` event14 JNI code
was already linked in `reference_compat/src/r536_no_hit_delay_jni.cpp`.
R1130 adds five *thin* JNI aliases for the original
`dev.slinkywinky.instrument.InstrumentationProbe` Java class.
They delegate to the **same R536 C++ create/request/state/evaluate/close
functions and the same handle table and C++ policy**; no Java policy
mirror, second native manager or new action is authored.

The separately consented operator mode is:

`--original-nohit-native-shadow-readonly-r1130`

Its Java Attach agent mode is:

`minecraft-original-nohit-native-shadow-readonly-r1130`

It reuses the supported Windows EXE → Java 8 Attach →
SHA-pinned original `ave` retransformation → exact
`ave.s()V` client-thread callback and `ave.aw()V` normal-return
hook. The operator must explicitly set all previous read-only
and original-click counter consents and additionally
`SLINKYWINKY_ORIGINAL_NOHIT_NATIVE_SHADOW_READONLY=1`.
Synthetic Attach modes are refused, the source is pinned to
the admitted Minecraft classloader, and the session is capped
at **20 original client ticks**.

## Native event14 data — still observational only

Only once the actual game thread has a world, player, no GUI,
an admitted original `ave.ag:I` reader, and a valid JNI
world/player observation may a new read-only native R536 shadow
handle be created. The handle starts C++ module requested but
not active; the receipt confirms that exact pre-input state.
This request is only a shadow native policy session: it never
enables a gameplay action, an attack writer or a ClickGUI.

Every admitted original `ave.aw()V` normal return:
1. Is first accepted by the existing original source clock fence
   and read-only native event15 receipt.
2. Reads original `ave.ag:I` in the same game thread with the
   original singleton/world/player/GUI epoch checks.
3. Supplies only primitive values to the genuine C++ R536
   event14 function: world present, original click-function return,
   real observed cooldown, mode 0, target unknown, and item-use
   unknown. It never asserts real physical mouse provenance.
4. Requires an admitted/requested/active, monotonic generation,
   replay-free JNI result; the native clear *proposal* must
   equal `(counter > 0)`, and no swing proposal is permitted.
5. Updates only diagnostic counters. **No code calls the
   separately dormant `OriginalVanillaNoHitDelay189FieldTrial`,
   changes `ave.ag`, sends a packet, synthesizes input, or
   enables a gameplay module.**

Closing the finite session retires the native shadow handle on
the game thread before the existing R1090 reader, source fence,
main JNI session and original bytecode are released. A final
`R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS` may appear
**only after the restoration worker has independently accepted**
the original class hash, the full original source/JNI
20-tick session, matched source/native event counts and
successful shadow JNI teardown.

## CI, executable native proof, and source contracts

The Windows standalone CMake build includes
`r1137_java8_original_nohit_real_cpp_native_shadow`.
This Java8 test actually loads the first-party C++ JNI DLL,
reflectively calls the *production*
`InstrumentationProbe.nativeR1130NoHit*` symbols, exercises
mode0, zero-counter, no-click, selective-miss, replay, invalid
typed data, foreign thread, native disable and session close.
It **does not launch or connect to Minecraft**. The test
must not be described as a genuine original source callback.

`tests/test_r1130_original_nohit_cpp_shadow.py` requires
the entire original loader/Java/C++/callback/teardown wiring
and enforces that the dormant game-field writer is unreachable.
The `r1130-original-nohit-cpp-shadow.yml` workflow executes
source/mutation tests separately from the actual JNI Windows CTest.
The existing R1100 receipt verifier was corrected in R1129 to
use the real `GAME_THREAD_HOOK_INSTALLED class=ave` marker.
R1140/R1141 additionally parse the strict original-to-C++
shadow transcript, checking four new shadow receipts against
the base R1100 source/JNI/restore lifecycle, with synthetic
negative transcripts never reported as real-game success.

## Remaining blockers before the source becomes a real module

Authenticating `ave.aw()V` normal-return does not prove a
hardware primary mouse event or historical commercial Slinky
event14 timing. The production writer remains unreachable,
native module enable/disable UI and original physical input
pairing are not integrated, the actual original in-world
field write/readback and cleanup remain untested, and
all 66 modules are **not yet reconstructed**.

The R1130 path is opt-in and returns **proposals only**.
