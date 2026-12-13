# R1049–R1051 · Two actual Minecraft 1.8.9 WorldClients with one R308 JNI owner

## Verified prerequisites and limits

The distinct R1048 exact-head `1ab121a497a46b261f1ca5b5c3fd8776f0871d50`
finished **39/39 GitHub Actions PASS**. R1046's isolated Minecraft
singleplayer R308 JNI Player ESP 64-GL-frame world unload and event26
retirement are accepted. R1047's Java8/C++ JNI off-game new-world and
new-handle rejoin test also passes.

Neither result proves actual **two** independent `WorldClient`
sessions and 64 positive native-styled frames *in both*. R1050
adds a new trial to answer that gap. This document describes the
test contract; it is **NOT yet runtime acceptance**.

## Three explicit gates, never a normal client module

The new profile needs all four Gradle flags:
`-Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi -Pr1043StyledUnloadCi -Pr1050TwoWorldStyledCi`.
It also requires `GITHUB_ACTIONS=true` and all four independent
environment variables
`SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1`,
`SLINKYWINKY_R1034_STYLED_SCREEN_CI=1`,
`SLINKYWINKY_R1043_STYLED_UNLOAD_CI=1`,
`SLINKYWINKY_R1050_TWO_WORLD_CI=1`.
The original R1027 constructor still requires the offline account
`R307Offline` and the unique temporary gameDir
`slinkywinky-r307-independent-forge-R1027CI`.

The new world is named `R1050-second-local-only` and created via
**real** `Minecraft.launchIntegratedServer` with `WorldSettings`,
not by mocking a world or overwriting `Minecraft.theWorld`.
Both worlds use the original Forge Minecraft 1.8.9 game process,
the actual FML event buses, first-party C++ JNI R299/R308 controller,
event0/18/6/7 source pipeline, R307 source pixel projection
and real Xvfb/Mesa OpenGL. The only intentional world writes
are the original WorldClient lifecycle and the one explicitly
authorized `EntityOtherPlayerMP` CI fixture **per world**.
No user/online multiplayer world is eligible.

## World 1 → event26 → World 2

1. World 1 must produce one real source-eligible dummy player, a
   native JNI Player ESP row, positive source-selected RGB and
   **64 styled OpenGL frames** with no GL error.
2. On Minecraft ClientTick.END, actual `loadWorld(null)` must
   remove both client world and player. First-party JNI source event26
   then must clear all three ESP controller row families and
   `assertRetiredScreenStyleBlocked` must observe native C++
   and Java stale-style refusal while the original JNI handle is
   still open.
3. Before releasing the first world receipt, retain its world
   token, player token, generation, world object identity, and
   **the native Java session object pointing to the same C++ handle**.
   The R300 sampler performs `retire()`, not `close()`.
4. The preview drops old camera, screen geometry, source phases
   and 64-frame counters. It explicitly presents the disposable
   Minecraft main menu and defers the second integrated-server launch
   by at least **four client ticks**, allowing the registered
   first-party R1027 fixture to observe the null/null owner and
   destroy its former dummy identity. The old player cannot be
   migrated or simply re-labeled.
5. The same Minecraft process launches a new, distinct isolated
   `WorldClient`; the fixture must insert a **new actual**
   `EntityOtherPlayerMP`, one client-world write for world 2.
   No third world, additional roster member or online player
   is authorized. The old world object must not match the new.
6. R300 returns a **strictly increased generation** and different
   world/player tokens. A new staged R308 source-style payload
   runs through the **same first-party JNI session** (not a fresh
   synthetic C++ session), event0/18/6/7 and real camera GL.
   Native row source identity and CI-only palette are checked again.
7. World 2 must independently complete another **64 positive
   styled GL frames**, a second actual `loadWorld(null)`,
   event26 zero rows, and Java/native C++ rejection of the
   second-world stale style while preserving the original C++
   JNI handle.
8. The game shuts down and the independent source script strictly
   verifies two actual fixture inserts, two complete R1035 styled
   success lines, two event26 retirement lines and all separate
   second-world markers **in order**. Forbidden source-abort
   and original-commercial `VERIFIED` markers fail the test.

The R1046 freeze of source PlayerTick, world-render event6 and overlay
event7 between frame 64 and actual event26 is preserved for both
worlds. Existing R1035 and R1043 workflows remain separately executable,
without the new profile.

## Accepted R1050 two-world runtime evidence

**R1053 exact commit `397923d402767ab23848a6a36be78d875ac75c39`:**
R1050 GitHub Actions workflow run `48423097456` succeeded in both
the source-contract and **actual integrated Minecraft 1.8.9** game job
`148732304012`. The real game log verified:

- Two distinct real integrated-server `WorldClient` instances, each
  with its own source-world entity fixture, and one shared C++ JNI
  session across both worlds.
- **64 first-party JNI styled OpenGL frames in each world**, one native
  R299 player row, correctly source-aligned projection, `glError=0`.
- Two actual `loadWorld(null)` transitions and two native source
  event26 zero-row and Java/C++ stale-style rejection cycles.
- Different world/player source tokens and a strictly increased native
  generation across world replacement.

Exact accepted terminal marker:
`R1050_REAL_MINECRAFT_189_TWO_WORLD_R308_JNI_GL_EVENT26_PASS
realWorlds=2 firstPartyCppJNI=1 independentWorldFixtures=2
styledGlFramesEach=64 realNativeEvent26Each=1
sameJNISession=1 generationsDistinct=1 staleStylesDenied=1
originalCommercialRuntime=UNVERIFIED`.

The overall R1053 suite was **37/40 PASS**; three unrelated workflows
failed, including two Forge Maven HTTP 524 dependency resolution errors
and one F6/X11 GUI run without its required startup marker. Those
failures do not invalidate the independently successful R1050 job, but
do prevent claiming an all-green exact R1053 commit.

## R1054 — active second-world C++ JNI isolation (pending CI)

The accepted two-world trial proves rejection after native event26.
R1054 adds a different negative witness **during the second world's
actual R308 event7 style phase**, after a positive current-world
`screenStylePlan` and before the genuine world-two styled GL draw.

The live Forge callback preserves the exact first-world event7
`Result` before first-world event26. In world two it proves a
different world/player token, greater generation and SAME still-open
native session. It then invokes `assertForeignStyleRejected(old,new)`,
which deliberately calls first-party native
`nativeScreenStyleRows` with the old-world identity while the
new-world style data is live. C++ must independently reject the old
identity. A Java-only receipt mismatch cannot satisfy this witness.

The source shell requires ordered
`R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE`
before the second 64-frame GL acceptance and its second event26.
Four additional adversarial source tests guard the real native call,
retention of the old source receipt, result flag and required
game marker. The second-world final retirement now also requires
the live C++ old-world denial witness.

**R1054 accepted at exact R1055 commit `c78cac7fc9e899e6d4ac542c7d52e49e0047c8cf`:**
all 40 GitHub workflows passed. Independent actual-game job
`148754241531` confirmed first-party C++ JNI denial of world one's
old source style while world two's R308 event7/current native style
was still valid, before another 64 styled GL frames and native event26.
Its explicit final receipt includes
`activeSecondWorldRejectsFirstWorldStyle=1`.
This establishes a live isolated *two-test-world* session boundary,
not original commercial SlinkyWinky rendering or settings parity.

R1056 now separately tests DIFFERENT native RGB/line-width settings
transactions between the two worlds; see
`docs/R1056_R1058_TWO_WORLD_NATIVE_STYLE_TRANSACTIONS.md`. This
later test remains pending exact-head CI.

## Acceptance and non-claims

The independent workflow
`.github/workflows/r1050-real-player-two-world-style-jni.yml`
uses JDK8, exact C++ JNI rebuild, official SHA1 Minecraft assets,
Ubuntu 24.04 with Mesa/OpenAL and real Xvfb, and an isolated TEMP
Minecraft gameDir. It runs its own adversarial source suite,
the previous R1034/R1043 checks, CMake native CTest and real-game
integration with bounded log evidence. Every new change requires
**new exact-head** verification; the accepted R1053 record cannot
prove R1054 active cross-world JNI negative reads have passed.

R1050 does NOT claim original commercial SlinkyWinky settings,
real multiplayer relationships or player roster, original
event18 callback priority, original GUI rendering, standalone
DLL/injector activation, source pixel equality or full parity
for all 66 target modules. These remain separate reconstruction gaps.

## CI-only stalled world-unload JVM evidence

The R1050 real Minecraft CI workflow intermittently completes a first
or second world's 64 styled GL frames and records network close, but
never reports return from the real `Minecraft.loadWorld(null)` call.
The existing marker watchdog must **continue to fail** when this happens:
a successful JVM render or disconnect is not a native event26 receipt.

The source driver now performs one read-only, time-bounded JDK `jcmd
Thread.print -l` capture before reporting a timed-out post-disconnect
acceptance marker. Process selection requires one live JVM with the R1050
and R1043 exact opt-in system flags and the CI-only offline account.
It never signals or restarts Minecraft. The 384 KiB cap and separately
hashed forensic entry support root-cause stack inspection without changing
gameplay or CI acceptance.

If the JVM cannot be identified or attached, the diagnostic records
that limitation and the original test remains failed. This capture is
exclusively for the ephemeral R1027 gameDir on GitHub Actions; it does
not authenticate original standalone source or runtime.

## R1280 · isolate the 1.8.9 integrated-server disconnect race (unaccepted)

After R1272 native/JNI acceptance, exact-head R1050 run `49068587409`
again completed two distinct genuine Forge WorldClient render phases,
including the second 64 styled JNI GL frames, but hung during the
**second** real network disconnect. Run `49067518548` had stalled
on the **first** disconnect. The bounded jcmd capture shows the game
thread in `IntegratedServer.initiateShutdown()` awaiting its server
executor after server-side logout and shutdown. This is a genuine
game lifecycle reliability problem, not an R308 C++ parity failure.

Vanilla Minecraft 1.8.9's `Minecraft.loadWorld(null)` calls
`IntegratedServer.initiateShutdown()`; that method synchronously
waits for a scheduled server-thread task. Closing the local channel
first allows `NetHandlerPlayServer.onDisconnect` to shut down the
server independently, leaving the client's later scheduled task
unexecuted. Relevant first-party-independent reference sources:
https://github.com/YouM02/mcp-1.8.9 and Mojang issue MC-92255.

R1280 is a **CI-only candidate lifecycle correction**, not yet real
Minecraft acceptance or original standalone parity:

1. Verify the pinned original client world/player, actual local open
   `NetworkManager`, and active integrated server.
2. On Minecraft's original game thread, call
   `NetworkManager.disableAutoRead()` before cleanup to prevent
   further local packet reads during source-world retirement.
3. Call the unmodified `Minecraft.loadWorld(null)` while the
   integrated server is still alive. The game itself owns its first
   `initiateShutdown()`, not our preview or a synthetic worker.
4. Verify the real client world and player are null, then close the
   retained local `WorldClient` channel. The previous
   close-before-loadWorld order is expressly rejected.
5. Preserve both genuine native event26 zero-row and cross-world
   stale-style denial witnesses, all 64-frame GL/first-party JNI
   requirements, and two independent-world source identities.

Markers `R1280_LOCAL_CLIENT_PACKET_READ_PAUSED`,
`R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED`, and
`R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED` must occur in
that order; for R1050 they must occur twice. The original R1050
forensics capture must also trigger if the game hangs *before* the
post-unload close marker. If this path still fails in real CI,
retain the failure and its dump; do not infer acceptance from the
source-contract suite alone.
