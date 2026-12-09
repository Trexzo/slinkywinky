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

## Acceptance and non-claims

The independent workflow
`.github/workflows/r1050-real-player-two-world-style-jni.yml`
uses JDK8, exact C++ JNI rebuild, official SHA1 Minecraft assets,
Ubuntu 24.04 with Mesa/OpenAL and real Xvfb, and an isolated TEMP
Minecraft gameDir. It runs its own adversarial source suite,
the previous R1034/R1043 checks, CMake native CTest and real-game
integration with bounded log evidence. No prior successful log
can substitute for **exact-head** live CI acceptance.

R1050 does NOT claim original commercial SlinkyWinky settings,
real multiplayer relationships or player roster, original
event18 callback priority, original GUI rendering, standalone
DLL/injector activation, source pixel equality or full parity
for all 66 target modules. These remain separate reconstruction gaps.
