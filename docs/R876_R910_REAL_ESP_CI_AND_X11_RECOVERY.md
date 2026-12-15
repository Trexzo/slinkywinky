# R876–R910 — restore real Item ESP source admission, isolate JNI source audits, diagnose X11 F6

**Scope:** one consolidated GitHub-only repair of actual Minecraft 1.8.9
integration paths on draft PR #5. No direct original-client injection
or normal-user game-profile modification; the original 66-module fidelity
goal is incomplete.

## Evidence from exact R875-head CI

At commit `2442b29a`, the fast R850 executable shell/receipt suite,
R765 native Chest plan and Java8 checks, R733 real Forge eight-frame
No Hurt Cam source trial, and experimental Forge JAR build passed.

Three independent failures remained:

1. **R875 Item ESP** successfully built the real C++ JNI library,
   compiled the game and started the actual Forge client, but crashed
   in `ForgePreview.initialize` with
   `R300 TEMP-only read-only admission denied`, *before spawning
   the integrated-server diamond fixture*. The newer exact
   `slinkywinky-r304-independent-forge-R861CI` name did not fit the
   historical R300 regex. This is profile admission failure, not
   evidence about C++ R298 rendering.
2. **R789 source mutation audit** rejected only one case: its
   R780 Chest profile check searched the entire Gradle file for
   `libslinkywinky_jni.so`. The new independent R861 Item
   profile contains the same legitimate library filename. Replacing
   the Chest filename with `fake_jni.so` erroneously left an Item
   occurrence and the audit reported PASS. No Chest native runtime
   problem was demonstrated by this failure.
3. **R750/R738 real X11 F6 input**: Minecraft actually requested and
   entered the isolated world, the X11 driver found and focused the
   LWJGL 2 Minecraft window, and the Java trial emitted
   `R738_REAL_FORGE_OS_INPUT_READY`. The driver sent X11 F6 but the
   game did not emit `R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED`.
   The exact problem is between OS focus and the game's registered
   KeyBinding. It cannot be called a successful hotkey integration.

## R880/R884 exact native Item ESP world admission

R880 adds a *distinct* Java 8 source gate:
`R880R300ItemCiAdmission.check`. The only positive is a direct
canonical JVM TEMP child named
`slinkywinky-r304-independent-forge-R861CI`, with dummy
`R304Offline` game identity, true GitHub Actions environment,
`SLINKYWINKY_R861_ITEM_CI=1`, active R861 Gradle profile, all
Sprint/R300/R301/R303/R304 source owners and exclusive R304
singleplayer profile. Nested, sibling, foreign-temp, null, wrong-user,
non-consented, disabled-native or conflicting profiles are denied
with reason-coded results.

The R300 Forge startup gate invokes this check **only** when
`R861_REAL_ITEM_CI` is active. The R790 Chest CI gate and historical
R300 player/world admission are unmodified. An explicit
`R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS` receipt is now
required by the actual R861 shell and the executable R872 log tests.
The Item ESP collector continues to label the one server-side
fixture spawn as a **CI fixture world write**, not an ESP module write.

R884 adds a pure Java 8 smoke test with one accepted profile and
16 independent refusals. It is included in CMake CTest and the
R875 source CI job, which now must pass before the expensive native
build and real-client launch. This tests the admission implementation,
not graphics acceptance.

## R885 scoped same-commit Chest JNI checks

The R780 source audit now verifies **every** required R766 Gradle
gate inside the R766 profile's own block rather than searching the
entire file. Its existing adversarial test removing only that JNI
reference now fails correctly even when an Item ESP block uses the
same real JNI filename. R780's actual X11/GL acceptance still
depends on its own real Minecraft run.

## R895 X11 first-focus recovery and evidence

The R738 and R780 CI-only shell drivers each request a genuine
in-game LWJGL focus grab through one automated right-button X11 click
*after* the world is ready and *before* pressing F6 or F4.
This is distinct from the single left-button click used **after**
each real Minecraft `GuiScreen` opens. Neither input is physical
human input; neither directly calls a GUI callback or synthesizes
`KeyBinding.onTick`.

The isolated R717 trial now records whether raw LWJGL F6 was ever
down, whether Minecraft reported `inGameHasFocus`, whether the
keyboard is created, and whether the existing Java game hotkey
callback accepted the key. It retains all previous eight-frame
field readback and restoration gates.

The R750 and R780 source audits and executable R842 tests now
require the separate focus-grab order and distinguish it from the
real GUI click. R738 logs raw LWJGL F6 observations and R780 also
logs raw LWJGL F4 observations, without claiming physical human
input or original SlinkyWinky keyboard parity. Normal/manual F6/F4
profiles remain unchanged.

## Acceptance boundaries

On this new exact commit, independent GitHub Actions still must prove:

- R875: real integrated-server dropped diamond, positive
  first-party R298 native ItemDraw, 64 nonempty actual Forge
  `RenderWorldLastEvent` GL11 item frames, and clean retirement.
- R750: real automated X11 F6 hotkey through Minecraft
  `KeyBinding.isPressed()`, genuine GUI click callback and eight
  paired field render/restore receipts.
- R780: real automated X11 F4 GUI activation, genuine integrated
  chest server fixture and 64 positive native R297 GL frames.

Passing source contracts, CTest, an artifact build or synthetic
receipt parsing **never** substitutes for real gameplay evidence.
Original commercial SlinkyWinky event-0/18/6 priorities, original
render colors/pixels, persistent native module toggles and 66-module
parity all remain unverified. Draft PR #5 stays unmerged.
