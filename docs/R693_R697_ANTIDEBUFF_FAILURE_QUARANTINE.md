# R693–R697 — Source-bound Anti Debuff failure quarantine

**Scope:** existing fifth, separately consented Anti Debuff **Forge 1.8.9
singleplayer TEMP trial only**. This patch is a combined GitHub batch.
No binary or local installation is required between commits.

## Implemented

- **R693:** the Java 8 source owner now quarantines itself after a Port
  callback fails, native field readback is inconsistent, or a partial
  blindness/portal write raises. A closed owner cannot retry the next tick.
  This **does not restore prior potion or portal values**: restoration is
  absent from the source behavior, and partial writes can already have
  modified Minecraft fields before a failure.
- **R693 regression:** nine executable Java 8 cases exercise partially
  written portal fields, false readback acknowledgments, thrown source
  reads, invalid portal state, consent/GUI refusal, same-world re-enable,
  world drift, and foreign-thread ownership.
- **R694:** real first-party C++ JNI Anti Debuff decisions are consumed
  by a deliberately failing Java 8 Port. Tests require owner quarantine,
  independent native module disable, and no unrelated module activation.
  The Port is in memory; no genuine Minecraft session is claimed.
- **R695:** 4,096 monotonic owner ticks with 16,384 invalid replay,
  epoch, consent, and native-disable attempts. Successful effect writes
  must occur at most once while the fields remain cleared.
- **R697:** source mutation tests, dedicated CI workflow, CMake Java 8
  compilation, and CTest registrations for all three executable suites.

## Acceptance boundaries

- New GitHub checks must succeed on the **exact batch head commit**.
- A successful CI run proves this selected field-owner/JNI path, **not**
  the private Slinky original-event-18 dispatcher or the full original
  66-module behavior.
- All optional native-effect controls remain OFF by default and require
  separate opt-in. The original three-module profile is unchanged.
- True original-client parity still needs a source-matched event-18
  callback, original runtime testing, and verified behavior for the
  remaining modules. Nothing in this batch changes that status.
