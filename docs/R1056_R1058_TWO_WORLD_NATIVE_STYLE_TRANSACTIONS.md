# R1056–R1058 · Two real-world native R308 source-style transactions

## R1055 exact-commit accepted baseline

At source head `c78cac7fc9e899e6d4ac542c7d52e49e0047c8cf`,
**40/40 GitHub Actions workflows PASS**. Its independent R1050
real Forge 1.8.9 job `148754241531` succeeded and emitted:

`R1050_REAL_MINECRAFT_189_TWO_WORLD_R308_JNI_GL_EVENT26_PASS
realWorlds=2 firstPartyCppJNI=1 independentWorldFixtures=2
styledGlFramesEach=64 realNativeEvent26Each=1
sameJNISession=1 generationsDistinct=1 staleStylesDenied=1
activeSecondWorldRejectsFirstWorldStyle=1
originalCommercialRuntime=UNVERIFIED`.

The live R1054 first-world receipt was rejected by **native C++**
while second-world R308 event7/current-world style was valid. R1055
also passed the formerly flaky experimental Forge JAR, R1029 2D
and R750 automated X11 F6 GUI workflows. Those are evidence from the
exact R1055 commit, not proof of any *new* R1056 change.

## Why this milestone

R1034/R1035 proved real native style drawing, but used one constant
CI-only RGB + line width across every world. R1050/R1054 proved
same-JNI world replacement, teardown, and cross-world receipt denial.
They did not establish that the C++ owner can **change its selected
render style** after a real game-world boundary and still produce a
correct source-index-aligned GL image.

R1056 adds a separate CI-only source-style transaction in world two,
requiring new first-party JNI settings **before native event0** and
strictly verified **after native event7**.

This is *not* reconstruction of the original commercial setting UI.
Both palettes, flags and line widths are deliberately invented,
synthetic, test-fixture data; neither real multiplayer UUID names
nor player relationship preferences are inferred.

## Exact behavior

1. An independent `-Pr1056TwoPaletteCi` mode additionally requires
   `r1027RealPlayerScreenCi`, `r1034StyledPlayerScreenCi`,
   `r1043StyledUnloadCi`, `r1050TwoWorldStyledCi`,
   `GITHUB_ACTIONS=true` and **all five** corresponding distinct
   `SLINKYWINKY_R*` CI signals. It is rejected for normal clients
   and incompatible Chest, Item, No Hurt Cam and Player 3D profiles.
2. World 1 continues the accepted default R1034 style with one known
   native R299 row: RGB **(0.20, 0.65, 0.90)** and line width
   **1.50**, 64 genuine OpenGL styled frames, real
   `Minecraft.loadWorld(null)`, native event26 zero-row cleanup.
3. World 2 receives a fresh isolated test entity and must produce a
   strictly new source world/player epoch in the **same first-party
   C++ R308 JNI owner**. `stageSecondWorld` verifies one self plus
   one exact known synthetic dummy, then sends a DIFFERENT native
   `SourceStyleSettings` transaction before event0: RGB
   **(0.80, 0.30, 0.15)**, line width **2.25**.
4. The real Forge PlayerTick may observe world two **before** the
   separately registered actual `EntityOtherPlayerMP` fixture has
   been inserted. The stage must permit one self-only source player
   and return `false` for the *positive* style-ready witness while
   still staging exact C++ JNI settings. It admits a maximum of
   one additional player, only the approved synthetic fixture UUID.
   Only the actual two-player receipt can return `true` and
   establish the native-source-ready flag; never turn a missing
   dummy into a synthetic positive claim.
5. Following native event0/18/6/7, `drawVerified(...,true)` checks
   native `SourceStylePlan` authority, generation, world identity,
   exact four style properties, and source-index alignment **before
   rendering real GL**. No Java replacement RGB or fake pixel
   renderer is permitted.
6. The established R1054 native C++ old-world receipt rejection must
   still succeed during world two's valid event7 phase. The second
   world must then complete its own **64 genuine styled GL frames**
   and second event26 / C++ and Java stale-style revocation.
7. Driver `tools/run_r1056_two_palette_player_style.sh`
   verifies first-world and second-world C++ style receipts
   individually, in order, and emits
   `R1056_REAL_MINECRAFT_189_TWO_PALETTES_NATIVE_JNI_GL_PASS`
   only after both native palette and GL contracts pass.
8. New dedicated real Forge workflow runs JDK8, first-party
   C++ JNI build/CTest, official SHA1 assets, Ubuntu 24.04
   Mesa + Xvfb, source regression tests, then actual Minecraft
   renderer. The mode cannot be triggered from normal game
   startup or an arbitrary local profile.

Older R1035, R1043 and R1050 workflows keep their independent
existing single-palette acceptance unchanged. The source contracts
preserve their own fail-closed Gradle authorization conditions and
the legacy-pinned graphics runner.

## Validation and remaining work

R1056 includes an adversarial source-mutation suite (22 tests) for
native stage, alternate RGB/width, actual JNI style reads, real
OpenGL, independent Gradle mode, the retained R1054 live negative
cross-world read, 64-frame evidence, and truthful nonclaims.

**Status at authoring: R1056 exact-head real-game verification PENDING.**
Until that passes, the accepted R1055 real-game results are the only
grounded runtime claims. The profile does **not** prove original
commercial GUI settings, authentic multiplayer color/relationship
logic, original standalone Java/C++ injection, or all 66 target
modules' gameplay parity.


## R1062 startup guard

The second-world source style adapter now accepts a **transient
one-player self-only** real WorldClient snapshot while the independently
registered R1027 test entity is not yet inserted. It stages the
alternate native settings on that already-valid source tick but
returns `false` for positive dummy evidence. Once exactly one
known source dummy appears, it returns `true`; two other/duplicate
or unrelated players still fail closed. Three adversarial source
tests enforce that startup behavior. This is a startup/lifecycle
guard, not recovered original-player behavior. New exact-head
Minecraft CI is required to accept it.
