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

**Acceptance status:** this document records the intended exact
acceptance, not proof it has passed. Only the matching live CI workflow
logs and success status can establish R1043 runtime acceptance.

This is still a fixture-world lifecycle demonstration, not proof that
all 66 commercially original SlinkyWinky modules are reconstructed.
Authoritative original GUI settings, authentic multiplayer player
relationships, rendered pixel parity and standalone client activation
have not been recovered in this trial.
