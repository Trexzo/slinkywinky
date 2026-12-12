# R708–R716 — sticky native-source lineage and pre-write validation

Combined GitHub-only continuation of draft PR #5. This batch is additive
to R665–R707, not a local installation. **It does not establish 100%
reconstruction of the original 66 SlinkyWinky modules.**

## Actual production owner changes

- **R708:** `R666OwnedAntiDebuffSourceActions` records the first accepted
  world, player and movement-input object identities. `release()` on F7
  disable resets the active lease, **not** this original-source lineage.
  A new object using the old JNI generation is permanently refused and
  the owner is retired, rather than silently rearmed.
- **R710:** proposed blindness duration and BOTH portal-distortion values
  are validated before invoking the Java field writer. Negative duration,
  NaN, infinity and source-world identity drift during observation cause
  a terminal owner refusal **before either field is modified**.
- **R710:** post-write world/player readback and native proposal ACK remain
  required; mid-write failures still preserve partial values and retire
  the owner without invented rollback.

## Executable integration (not simulated statuses)

- **R709:** real Java 8 source-action executor with independently replaced
  world, player, and movement objects; healthy F7 OFF/ON cycles remain
  admitted only for fresh ticks on the exact same source objects.
- **R710:** validates negative blindness duration, NaN and infinity portal,
  source identity drift during read, zero-duration behavior and settings
  that legitimately exclude blindness writes.
- **R711:** actual first-party C++ JNI Anti Debuff proposal twice across
  module OFF/ON; an old owner rejects a new field Port with unrelated
  world/player identities even when the JNI generation appears equal.
  A genuinely fresh Java owner can independently use the native proposal.
- **R712:** two repeatable 8,192-frame in-memory sessions with 65,536
  negative policy/replay observations across the pair; no extra writes.
- **R713:** No Hurt Cam's old-player MAX-sentinel cleanup remains isolated
  and can restore correctly after an unrelated Anti Debuff owner refuses
  a new world.
- **R714:** exhaustive 511 denied combinations of nine native admission
  flags; the one fully consented combination is accepted, then its
  original source tick is refused on replay.

All six suites compile with Java 8 and execute through the project
CMake + CTest integration. The dedicated Actions workflow continues to
build genuine first-party C++ JNI, then runs the full R693–R714 family.
R716 adds adversarial source-contract mutation tests that require the
**executed** Java test entrypoints, native JNI callsite, CTest registration
and fail-closed lineage/preflight ordering.

## Constraints and open work

The actual original Slinky commercial event-18 dispatcher has not been
verified or connected. Java Port fixtures are disposable; successful CI
cannot substitute for original-runtime parity testing. The five-module
Forge trial remains OFF by default without explicit TEMP singleplayer
consent. Other reconstructed controllers are not promoted to live
gameplay based on this work.
