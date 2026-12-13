# R1043–R1044 · genuine Minecraft Player ESP R308 world-retirement trial

**Baseline:** exact R1042 commit `3c90474af3c0e0184c9c5f30912643ce249fc27d`
passed 38/38 workflows, including first-party native Player ESP styled GL
(R299/R308), Item ESP, Chest ESP, and the isolated Minecraft 1.8.9 GUI
tests. The 64-frame R308 style trial itself was accepted at R1039.

## New lifecycle gap: finished GL is not session retirement

The earlier R1035 trial exited immediately after 64 actual event-7 styled
OpenGL frames, calling `stop()` and `mc.shutdown()` without exercising a
real `WorldClient` disappearance while the first-party native JNI session
remained alive. Prior pure-source event26 tests do not establish that the
client-world replacement path actually clears native Player ESP source
rows and invalidates old style access.

R1043 adds a **separately consented CI-only profile**, requiring all three
Gradle properties
`-Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi -Pr1043StyledUnloadCi`
and three environment flags
`SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1`,
`SLINKYWINKY_R1034_STYLED_SCREEN_CI=1` and
`SLINKYWINKY_R1043_STYLED_UNLOAD_CI=1`, plus `GITHUB_ACTIONS=true`,
canonical `R307Offline` dummy and a fresh disposable TEMP Forge gameDir.
It never operates on a user's real multiplayer world. Original commercial
event priority, GUI and standalone injector remain **UNVERIFIED**.

The independent R1043 workflow requires, in order:

1. Exact source-only admission, genuine Minecraft 1.8.9 integrated
   singleplayer world and the synthetic `EntityOtherPlayerMP` fixture.
2. Actual R300 player sampling, C++ R299 JNI collection, staged R308
   RGB provenance and source event 0/18/6/7 in owner order.
3. **64 positive real styled GL frames**, with the same health,
   camera/projection and GL-error acceptance as the established R1035 run.
4. Save the **same exact event-7 `ScreenPlan` and native owner receipt**.
   The R300 sampler and both real Forge rendering callbacks (world
   event 6 and overlay event 7) refuse to replace or render the saved
   receipt during the pending unload. Minecraft render FPS can exceed
   ClientTick cadence: preserving all three source phases is necessary
   to avoid silent 65th-frame acceptance or overwriting the native
   owner token before event26.
5. On Minecraft **ClientTick.END**, actively invoke the genuine
   `Minecraft.loadWorld((WorldClient)null)` on the calling Minecraft
   thread, and verify `theWorld==null` and `thePlayer==null`.
   This is a deliberate game-world change in a disposable CI world,
   not an action by the read-only ESP engine.
6. Existing Forge R300 disconnection detection dispatches actual JNI
   **source event26** on the exact retained R308 receipt. All three native
   controller row counts must become zero.
7. Before closing JNI, `assertRetiredScreenStyleBlocked` checks both:
   (a) the Java `screenStylePlan` API rejects that former owner receipt,
   and (b) **first-party native C++ `nativeScreenStyleRows` rejects the
   stale identity and previous style** while the same native handle is
   still open. No forged nil-return proof or Java-only assertion suffices.
8. Emit an exact retirement marker, close owner/sampler, shut down the
   test game, and accept only if ordered receipts, absence of native/
   GL/fixture aborts, and original-client **UNVERIFIED** labels hold.

The R1027 fixture's prior fail-closed world-change check remains the
default. Only this separately authorized R1043 profile permits its
own already-inserted synthetic player to disappear **with a null world
and null player** after the normal renderer completes. Any other
world/owner replacement is still rejected.

## CI, isolation, and limits

New `r1043-real-player-style-world-unload-jni.yml` is separate from the
existing passing R1035 workflow. Both use a distinct GitHub runner and
their own fresh canonical disposable TEMP gameDir. R1043 uses the same
verified JDK8, first-party C++ JNI, Java source contracts, official SHA1
Minecraft assets, Ubuntu 24.04 Mesa/OpenAL and real Xvfb GL.

R1043 introduces an adversarial source-mutation suite (24 tests) guarding
real `loadWorld(null)`, native event26 and all-zero rows, prior-frame
geometry, Java/C++ stale-style denial, staged style flags, per-profile
consent and retention of 64 real GL frames. R1040's runner pin audit now
also covers this new workflow.

**Exact-head runtime acceptance PASS:** R1046 source commit
`c8bf59a0ab8d1aec6fb851cdc85c2808e21d8e3f`,
first-party R1043 workflow run `48418432672`, integrated
Minecraft job `148713217922`, both source-contract and game jobs
**successful**. The real game log confirms the ordered markers:

- `R1043_STYLED_WORLD_UNLOAD_CI_SOURCE_GATE_PASS`;
- `R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS`;
- `R1043_REAL_STYLED_RENDER_EPOCH_READY`;
- `R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED`;
- `R305_SOURCE_EVENT26_UNLOAD_PASS`;
- `R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS`.

The exact game acceptance line:
`R1043_REAL_MINECRAFT_189_NATIVE_STYLE_WORLD_UNLOAD_PASS
firstPartyR308=1 realGLFrames=64 event26=1
nativeStaleStyleDenied=1 javaStaleStyleDenied=1
originalCommercialLifecycle=UNVERIFIED`.

The result establishes a **real isolated Minecraft 1.8.9 Forge
WorldClient unload and R299/R308 first-party JNI stale-style
retirement**, not original commercial runtime parity or live network
player provenance.

This is still a fixture-world lifecycle demonstration, not proof that
all 66 commercially original SlinkyWinky modules are reconstructed.
Authoritative original GUI settings, authentic multiplayer player
relationships, rendered pixel parity and standalone client activation
have not been recovered in this trial.

## R1047 — first-party JNI world-rejoin and fresh-owner regression

Following accepted *real-game* R1046 event26 teardown, the Java 8
native integration test `EspNativeReadOnlyPreviewSmoke` now requires
a separate off-game first-party C++ JNI rejoin contract, through the
existing executable `r301_java8_real_native_three_esp_controllers`
CTest. It tests, in strict source-identity order:

1. Same still-open R308 native handle: event26 must clear all three
   controller row families; `assertRetiredScreenStyleBlocked` must
   reject stale Java *and native C++* style on that handle.
2. New world and player objects, a greater generation and tick reset:
   reobserve the same native handle, then restage explicit synthetic
   source styles and run the actual first-party C++ event
   0/18/6/7/controller sorting and style reads. Stale event7 receipts
   from the previous world must remain invalid.
3. Event26 again and native style rejection, then close the first
   handle and create a genuinely separate C++ JNI session.
4. Fresh source observation and native event 0/18/6/7, positive
   R308 RGB row, plus **raw native C++ negative source-style reads**
   for both an earlier tick (same world) and earlier world while
   the new handle remains in a valid event7 style phase. The test
   does not rely on Java pointer inequality alone.
5. Native event26 on the fresh handle must again clear all rows and
   reject stale style access, and all sessions must close cleanly.

The CMake test checks exact runtime marker
`R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS`,
not just javac compilation. A separate 21-case source-mutation suite
rejects removal of C++ JNI stale-identity checks, source event26,
fresh-handle reconstruction and native source event18/style continuity.

**R1047–R1048 acceptance PASS:** exact R1048 commit
`1ab121a497a46b261f1ca5b5c3fd8776f0871d50` passed **39/39
GitHub Actions**, including the actual first-party Java8/native-C++
JNI rejoin CTest and its independently scoped source-mutation checks.
Unlike the accepted R1046 *single real WorldClient unload*, this
R1047 rejoin test uses deterministic **off-game** source receipts.

The next independent **R1050 two-actual-WorldClient trial** is
specified in `docs/R1050_REAL_TWO_WORLD_PLAYER_JNI_GL_EVENT26.md`.
It has not yet passed exact-head real-game CI and cannot be treated
as proven original client/module integration. Commercial original
rendering/configuration and all 66 target modules remain unverified.

## R1280 · CI-only integrated-server shutdown ordering update

The original R1043 isolated WorldClient unload test closed its local
Netty channel immediately before `Minecraft.loadWorld(null)`. When
server-side `onDisconnect` stops the integrated server first, the
client-side `IntegratedServer.initiateShutdown()` invoked by
`loadWorld(null)` can wait forever on a server-thread task. Recent
R1050 failures observed this race in first and second worlds.

The R1280 trial instead verifies a live local integrated client and
calls `NetworkManager.disableAutoRead()`, then the **unmodified**
Minecraft `loadWorld(null)`, then closes the retained WorldClient
channel. This protects packet cleanup and avoids deliberately stopping
the server before the game-owned shutdown call. No server state,
Minecraft class, JNI owner, or field behavior is patched.

The single-world R1043 runner now requires the local-read-pause marker
before the actual unload/event26 receipts. The two-world R1050 runner
additionally requires exactly two pause and close markers in the
correct order. R1280 remains pending exact-head real-game validation;
previous accepted R1043/R1050 evidence applies only to its own
historical source and runtime, not this new ordering.
