# R1054–R1055 · Live cross-world JNI refusal and bounded Forge Maven recovery

## Verified baseline

The R1053 exact-commit `397923d402767ab23848a6a36be78d875ac75c39`
independent R1050 game workflow passed on actual Forge Minecraft
1.8.9 (`48423097456`, integrated game job `148732304012`).
It admitted two distinct temporary `WorldClient` instances, 64
actual styled native R299/R308 GL frames **in each**, native event26
zero-row cleanup after **both** world unloads, new source generation
and the same native JNI handle across the two worlds.

The overall R1053 suite was **37/40**: ForgeGradle JAR job
`48423096837` could not fetch Maven metadata (HTTP 524);
R1029 `48423097010` did not reach its real-game admission because
MCP version discovery returned HTTP 524; and R750 `48423096698`
did not reach the first expected GUI marker during a long
cold legacy Maven dependency download. The R750 missing marker
is *not* enough by itself to prove a network cause, so the new
retry logic does not treat marker absence as a retry condition.

## R1054 — active second-world C++ read must deny world one

In addition to the already accepted world-one event26 stale-source
denial, R1054 retains the first actual event7 `Result` before
retiring its JNI source rows. When world two has **valid native R308
event7 style and geometry**, it requires the *same* native handle
to reject world one's old source identity **during live rendering**:

- current world source token, player token and generation must differ;
- original Java JNI session identity must be unchanged;
- the positive `screenStylePlan` for current world must run first;
- `assertForeignStyleRejected(old,new)` calls the actual first-party
  C++ `nativeScreenStyleRows` with old-world identity while the new
  R308 style is still active; Java-only rejection is insufficient;
- only then may the real Forge overlay draw world two's 64 frames,
  and the second event26 cleanup requires this negative witness.

The exact game log and script must include the single ordered marker
`R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE`
with `nativeRead=1 staleWorldDenied=1`, before the second
styled GL success and final world retirement. Existing original-
commercial renderer, user relationship data and ordinary module
controls remain **UNVERIFIED**. R1054 requires new exact-head CI.

## R1055 — reduce Maven 524 CI failures without weakening acceptance

The new `tools/run_r1055_gradle_network_retry.sh` wraps only the
original Gradle executable, with **at most three** attempts.
Every attempt streams its real stdout/stderr with the original
exit status preserved.

A retry is permitted only when a *failed* command has both:

1. An actual Forge/Maven host attribution
   (`maven.minecraftforge.net` / `repo1.maven.org` /
   `maven.org`), and
2. A transient HTTP status 429, 500, 502, 503, 504 or 524,
   or an explicit Maven connection-close/connect-timeout/read-timeout.

Even with a Maven transient, the wrapper must refuse another attempt
if the Minecraft client has started (real client/preview/game event
marker). It also refuses retry after timeout or SIGKILL-style exit.
Any ordinary compile failure, unit-test failure, GL/JNI assertion,
game source-abort or unknown error preserves its original nonzero
exit immediately.

The wrapper is wired only to the **three observed failure paths**:
the ordinary experimental Forge JAR build, the R1029 real Player ESP
screen driver, and the R750 actual X11 F6/GUI input driver. It does
not change environment consent, ForgeGL source actions, native C++
controllers, actual Minecraft X11 input or saved user game directories.
Old source audits now explicitly check the exact wrapped command
rather than the old direct Gradle invocation. The 10-case independent
offline test suite runs a temporary fake Gradle executable through
the REAL shell wrapper and verifies transient recovery, exhausted
attempts, no replay after game start, zero retries after compile
errors and preservation of the accepted game markers.

**R1054–R1055 exact-commit accepted:** `c78cac7fc9e899e6d4ac542c7d52e49e0047c8cf`,
**40/40 GitHub Actions PASS**. Independent real-game R1050 run
`48429548639`, job `148754241531`, emitted live
`R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE`
before 64 second-world GL frames and a second native event26. The
final source marker additionally required
`activeSecondWorldRejectsFirstWorldStyle=1`. The previously failing
Forge JAR, R1029 2D and R750 GUI workflows also passed at that
exact commit; an observed Maven HTTP 524 failure is not a game
fidelity assertion, and retries cannot conceal module failures.

The next independent R1056 style-settings transition experiment
is described in
`docs/R1056_R1058_TWO_WORLD_NATIVE_STYLE_TRANSACTIONS.md`;
it has **not** yet passed exact-head real-game verification.
Neither accepted R1055 nor pending R1056 establishes all 66
original commercial modules, standalone injector parity, authentic
commercial GUI settings or unmodified multiplayer gameplay.
