# R442 — pre-world native event-18 subscriber admission from GUI selection

**Status:** implementation and regression tests committed, final exact-head CI pending. This change only affects the opt-in first-party Minecraft 1.8.9 Forge single-player acceptance harness. It does not redistribute the decrypted Slinky archive or make the original standalone injector operational.

## Gap closed

R439 had a distinct native Anti Debuff event-18 subscriber; R440 preserved its JNI recipient identity. R441 synchronized the subscriber state to an acknowledged native GUI owner **after** world-update delivery, but the first world event still encountered an unconditionally enabled test descriptor. The first event therefore preceded explicit native GUI authorization.

R442 moves the initial selection earlier:

1. On the isolated Minecraft title screen, R416 has already accepted the real `R401FourNativeScreen` painted GUI request through the retained `R213NativeSprintBridge` / R390 JNI module owner.
2. Before launching the integrated single-player world, the test invokes `R435RunTickAgent.stageAntiDebuffSelection(mc, selection.requested)`. The receiving system-classloader Java agent independently checks the exact Minecraft client-thread owner, the absence of an active world, first-stage-only admission and the existing R438 CI flags.
3. The first `Minecraft.runTick -> WorldClient.updateEntities` callback passes the staged enabled bit and its owner-admission bit to `nativeBeginWorldUpdate`. The C++ `PhaseOwner` constructs the Anti Debuff `EventReplay` descriptor with that state. **No unchecked default `true` is used for R438's initial module selection.**
4. If the title-screen selection is false, event 18 still advances as a native *phase*, but no Anti Debuff callback is delivered. A dedicated C++ regression covers the initial disabled world and later explicit enable.
5. The R441 post-update selection synchronization remains, permitting authoritative later enable/disable transitions; duplicate title staging and duplicate same-tick synchronization both fail.
6. The R438 real Minecraft log-verifier requires the title-stage proof and its duplicate rejection **before** the first actual world-update marker, followed by existing native subscriber claims, real field actions, replay refusals and retirement.

The original R436/R437 tests remain compatible: they preserve the pre-existing first-party observer setup without a staged GUI selection and cannot use an unstaged R438 native claim.

## Acceptance

- `.github/workflows/r438-native-owner-field-action.yml`: real isolated Windows Java 8 JNI/Forge Minecraft field-action test, plus log negative controls
- `tools/verify_r438_native_field_action.py`: exact preworld stage-origin, order and duplicate-refusal checks
- `reference_compat/tests/test_r434_candidate_world_tick_sequence.cpp`: initial-disabled, later-enable native event18 callback tests
- The R436 event-phase verifier also accepts a genuinely disabled later callback-list state only after owner-sourced synchronization evidence

## Remaining authenticity boundary

The event dispatcher, descriptor and claims remain **first-party reconstructions**, not execution of candidate native callback RVA `0x44940`. Original Minecraft JVM injection, full callback priorities and timing, in-game GUI control, physical input lifecycle, standalone unload and 66-module behavior parity remain unfinished. The R416 field test still enables `blindness` and `nausea` with fixed test settings; binding those two original settings to source-authenticated GUI/native runtime state is a separate next milestone.

Do not merge or publish PR #5 as a completed Slinky client based on these acceptance tests.
