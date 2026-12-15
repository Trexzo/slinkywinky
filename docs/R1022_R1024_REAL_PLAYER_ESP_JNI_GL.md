# R1022–R1024 — real Minecraft 1.8.9 Player ESP native-JNI/GL acceptance

This batch continues draft PR #5 on the existing reconstruction branch.
No user-side installation, production-server modification, original
standalone client injection or extra network-connected player is authorized.

## Verified baseline

The preceding R1021 exact GitHub head `846988a6e99608907b4a0130e2652cf19a539f88`
completed 35 of 35 pull-request workflows successfully, including authentic
isolated Forge 1.8.9 F6 No Hurt Cam, native Chest ESP, and native Item ESP
test paths. This supports those experimental Forge tests only, not the
commercial original's 66 modules.

## Actual Player ESP gap

R299 already reconstructs native C++ player filtering, normalized health,
absorption, hurt time and farthest-first source ordering. R304 draws its
native PlayerDraw rows in actual RenderWorldLast OpenGL. But an ordinary
singleplayer flat world contains the local player and no remote player
eligible for R299's non-self filter. Previous code-compilation and
pure Java/C++ fixtures never demonstrated a **positive native Player ESP
row rendered by real Minecraft**.

## R1022 — controlled real-world source, no fabricated native data

The new GitHub Actions-only `-Pr1022RealPlayerEspCi` launch requires:

- Exact new, never-reused canonical direct JVM TEMP child
  `slinkywinky-r304-independent-forge-R1022CI`;
- `GITHUB_ACTIONS=true`, distinct
  `SLINKYWINKY_R1022_PLAYER_CI=1`, dummy `R304Offline` session;
- A same-commit compiled R301 first-party C++ JNI library and isolated
  R300/R304 source+renderer properties;
- No parallel Item, Chest GUI, F6 No Hurt Cam, Anti Debuff or other
  active game-action trials.

A Forge client-thread callback creates **one**
`EntityOtherPlayerMP` with a fixed, non-user GameProfile in the actual
isolated `WorldClient`, at an offset from the dummy local player.
It has health 12/20, absorption 2, and hurtTime 3. This is a
**synthetic client-world player fixture**, NOT a remote user, a server
player, or genuine multiplayer/network-protocol parity. The one fixture
insertion writes to the test client world. The ESP source sampler, C++
JNI and GL renderer themselves remain read-only.

The existing `ForgeEspWorldSnapshotPort.players()` now has an eligible
positive player in its actual Minecraft collection. R300, R301 and
the real first-party R299 controller must observe, filter and normalize
it with no Java fake-native-row bypass.

## R1023 — health, JNI and GL

The preexisting R304 renderer now has an explicit
`drawVerifiedPlayers` path that requires positive, finite, bounded
first-party player JNI rows and compares GL error before and after the
actual diagnostic 3D wireframe draw.

The first live row is required to show R299's normalized
health `(12+2)/(20+2)=14/22` and normalized absorption `2/12`,
with hurtTime greater than zero. These values must come from the
C++ PlayerDraw output and real WorldClient fixture, not Java test rows.
The experimental diagnostic 3D wireframe is NOT the original Slinky
visual style, font, 2D screen projection or commercial render pixels.

## R1024 — finite acceptance and recovery

The native Player ESP test completes only after **64 nonempty actual
RenderWorldLast GL frames** and confirms source owner, native R299
identity, GL error=0, one source fixture write and zero Player ESP
world writes. It then retires the native observer and shuts down its
disposable Minecraft process. Unexpected world identity, absent native
rows, failed GL or inconsistent source data aborts and cannot emit the
final PASS marker.

Java 8 exercises all 511 denied flag masks and exact temporary-world
profile admission. Python source mutation checks refuse removal of the
actual client-world insertion, JNI/GL call, original health normalization,
real Gradle runClient and explicit consent. CI also runs the official
SHA1-verified Mojang asset prefetch with its own r1022 consent and uses
bounded forensic artifacts on failure.

## Acceptance boundaries

- [ ] New exact-head R1024 GitHub Actions source and real-game jobs pass.
- [ ] Original standalone client native event-18 source verified.
- [ ] True online remote player (not a CI-only local fixture) parity verified.
- [ ] Native GUI, 2D projection, all original visual settings and pixel parity.
- [ ] All 66 modules reconstructed, genuinely enabled and accepted.

Until these independent gates pass, this is a **new experimental real
Minecraft test path**, not a completed commercial original-client module.
Keep PR #5 draft/unmerged; no incremental installation.
