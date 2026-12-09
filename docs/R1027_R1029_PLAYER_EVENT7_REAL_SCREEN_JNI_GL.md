# R1027–R1029: real native Player ESP event-7 2D screen acceptance

## R1033 — exact source from two live CI runs

On December 9, 2026, the combined R1032 head
`65855bc62795e7e9052d505a8eaa9bcedd7244f9` reached these verified results:

- **R1024 3D fully passed** the real Minecraft 1.8.9 test-client
  source check and end-to-end runtime workflow. The log shows one client
  `EntityOtherPlayerMP` fixture, R299 C++ JNI positive PlayerDraw,
  normalized health `14/22`, absorption `2/12`, observed hurtTime=0
  (normal tick decay), and 64 positive real `RenderWorldLast` GL frames.
  This confirms isolated Forge 3D diagnostic rendering only, not the
  original standalone client or a true multiplayer player.
- **R1029 2D failed after successful live-world admission**, source
  phase profile gates, local world creation and the dummy player
  insertion. The crash proof identifies
  `ForgePreview.onR303ChestWorldRender` ->
  `ForgePlayerEspScreenRenderer.capture`, where
  LWJGL 2.9.4's `GL11.glGetInteger(GL_VIEWPORT, IntBuffer)` demanded
  **16 remaining integer elements**, although the GL_VIEWPORT value
  itself has only four integer fields. Prior code allocated
  `BufferUtils.createIntBuffer(4)`. R1033 changes this to a
  **16-integer native scratch buffer** and still reads only the first
  four viewport fields. It does not relax camera validity, JNI
  identity, GL error checks, or render acceptance.

R1033 also makes the real-screen shell driver fail immediately on
actual R305 source-JNI/render abort receipts, rather than allowing
the CI-only dummy player to remain alive until its separate fixture
timeout. Four new mutation tests require the 16-int GL scratch,
the real LWJGL viewport query, the exact four output values, and
early source-abort detection. **R1029 must still pass its fresh
real-game 64-frame CI** before the 2D milestone is accepted.



## R1032 — exact live CI failures and integrated correction (December 9, 2026)

Both new Player ESP workflows had independent real-Minecraft outcomes at
R1031 commit `0870d2de7937345fcc51c58bdd7bb18c92241430`:

- **3D R1024:** real Forge 1.8.9, one synthetic
  `EntityOtherPlayerMP`, two real roster entries, one genuine
  first-party R299 C++ JNI player row, normalized health/absorption
  runtime receipt, and **64 actual OpenGL frames** all completed.
  Its shell acceptance failed *after* all the in-game success markers:
  the script still demanded `hurtTime >=1` while Java had correctly
  allowed the real entity animation to reach zero. The R1032 script
  now accepts the observable bounded `0..10` hurt animation interval
  while retaining exact `14/22` health, `2/12` absorption, positive
  native rows, 64 GL frames, original nonclaims, and abort rejection.
  The new 3D runtime test must pass before counting overall acceptance.
- **2D R1029:** the separate new real client reached
  `R1027_REAL_PLAYER_SCREEN_CI_SOURCE_GATE_PASS`, but crashed on
  `R300 TEMP-only read-only admission denied` before it could launch
  the test world. Existing R307's generic path-prefix gate could not
  independently authorize a new exact `R1027CI` world. The new
  `R1032PlayerScreenCiAdmission` is an explicit **canonical exact
  TEMP-child** gate, with independent CI consent, dummy identity,
  11 required source features, profile collision refusals, and
  checked world-directory existence. It is evaluated before legacy
  generic R300 admission, and does not change ordinary profiles.

A new Java 8 executable checks **16,383 denied combinations** of the
14 relevant admission flags, correct exact-child acceptance, and
rejections for overlapping profiles, normal usernames, wrong game
directories and null paths. Separate source mutation tests detect
removing canonical checks, original native phases, exclusive profile
separation, actual acceptance markers or genuine GL-run requirements.

No original commercial client source event, real multiplayer player,
pixel parity or all-66-module reconstruction is being claimed.
The next exact-head R1024/R1029 CI outcomes are mandatory.



## Integration target

Existing R299 native first-party C++ `PlayerEspController` had
native source rows, normalized health/absorption and farthest-first
ordering. R306/R307 had camera projection and recovered eight-corner
source geometry in a separate experimental Forge screen renderer,
but an ordinary singleplayer world has no non-self player to show.

R1022–R1026 added a genuine client-world *synthetic* player to test the
native R299 **3D world-space** renderer. This new R1027–R1029 work
independently tests the actual `R305` event-phase path:
`real Forge PlayerTick END -> source event 0/18 -> 6 -> 7 ->
first-party JNI ScreenPlan -> R307 recovered projection -> GL11`.

These are Forge test-mode events approximating original event semantics,
not authenticated original standalone SlinkyWinky dispatch or visual
pixel parity. Source reconstruction, view-angle assumptions and row
filters can still differ from the original client.

## R1027 — separate gated real Minecraft profile

The new test runs only on GitHub Actions with distinct consent
`SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1`, special Gradle property
`r1027RealPlayerScreenCi`, isolated `R307Offline` identity, and
an exact never-reused canonical direct JVM TEMP child
`slinkywinky-r307-independent-forge-R1027CI`.

A separate `ForgeR1027RealPlayerScreenFixture` adds one
`EntityOtherPlayerMP` to **only the local client WorldClient**, five
blocks ahead of the actual camera yaw. This is a fixed dummy,
not a real remote/network-connected player. It has health 12/20
and absorption 2 so the existing R300 world sampler and native R299
C++ source must produce normalized health `14/22` and absorption
`2/12`. The client fixture makes one intentional world write;
the Player ESP sampler, JNI and renderer remain read-only.

R1027 requires the original-mode phase flags used in the existing
R305/R306/R307 diagnostic chain. R861 Item ESP, R1022 3D Player ESP,
R766 Chest GUI, F6 No Hurt Cam and Anti Debuff CI modes are forbidden
in this same Gradle run. No normal user profile is enabled.

## R1028 — positive native source event 7 with actual camera

The actual `ForgePreview.onR303ChestWorldRender` observes phase 6
and captures real OpenGL modelview, projection and viewport matrices.
Its next `RenderGameOverlayEvent.Text` consumes native source event 7,
asks C++ R299 JNI for `ScreenPlan` and executes
`projectSource` followed by
`ForgePlayerEspScreenRenderer.drawSource`.

The isolated CI checks the **same one positive native player**
becomes **one actually visible 2D rectangle**, with the known
health and absorption result. It reads `GL11.glGetError()`
before and after the GL draw. The recovered eight-corner geometry
and source health-bar calculations are used, not invented Java
player rows. This verifies 2D diagnostic path admission in Forge,
not the original commercial rasterized GUI or GL state.

## R1029 — finite 64-frame genuine test

The 2D CI session counts **64 positive, real, OpenGL-accepted event-7
rectangles** before emitting its success receipt, retiring the JNI
owner and shutting down the local disposable Minecraft. Missing
positive rectangles, an invalid player world/phase, field-provenance
mismatch or GL error aborts. The shell driver verifies ordered
runtime receipts, the native R299 row count, normalized health,
64 positive frames, source projection and explicit original parity
nonclaims before emitting its own PASS.

A new GitHub workflow builds the exact native JNI library, runs
existing Java 8 source/native parity tests, SHA1-prefetches official
Mojang assets only into the isolated ForgeGradle cache, uses
real Minecraft 1.8.9 with Xvfb/Mesa OpenGL, and collects bounded
crash/runtime logs even when the game fails. Twenty-six adversarial
source tests cover profile admission, negative controls, actual
world-client player, native source event7, projection, GL,
source health, and retirement.

## R1030 — correction from actual prior R1026 live-game evidence

At head `0ec81c89`, actual GitHub Actions run `48378715731`
successfully launched Forge 1.8.9, created a true local
`EntityOtherPlayerMP`, observed two real `WorldClient.playerEntities`,
and confirmed **one positive first-party C++ JNI R299 Player ESP row**.
The first 3D GL frame then aborted at
`R1023 genuine native normalized Player ESP health mismatch`.

That earlier condition also demanded `first.hurtTime >= 1`, but
Minecraft legitimately decrements a client entity's hurt-time every
tick. The source fixture starts at 3 and the first checked render can
arrive after it decays to zero. This R1030 batch removes only that
unjustified static-positive hurt requirement and retains **both**
health `14/22` and absorption `2/12` assertions, native owner and
actual GL before/after checks. The new error message includes
observed native health, absorption and hurt-time if it still fails.

This is a **hypothesis-supported live-runtime fix**, not a proven
64-frame success; a subsequent exact-head real-game run is mandatory.

## Remaining acceptance

- [ ] R1026 original Player ESP real 3D runtime (64 nonempty frames)
      accepted at its own exact GitHub head.
- [ ] R1029 native Player ESP real event-7 2D runtime accepted at its
      own exact GitHub head.
- [ ] Original standalone client native event-18/7 dispatcher validated.
- [ ] Real multiplayer/networked player lifetime and identity semantics.
- [ ] Actual commercial Slinky HUD/ClickGUI settings, colors, pixel parity
      and original integration, not merely an isolated Forge test.
- [ ] Genuine gameplay parity and native lifecycle for all 66 target
      modules, none to be inferred from this fixture.

This change must remain on draft PR #5. It is not a user-side installer,
a production release, or original-client reconstruction completion.
