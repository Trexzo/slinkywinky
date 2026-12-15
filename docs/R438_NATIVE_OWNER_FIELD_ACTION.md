# R438 — native C++-owned event 18 claim directly admits Anti Debuff field action

**Scope: disposable single-player Minecraft 1.8.9 CI only.**
The R436 JNI phase bridge executes first-party EventReplay observers
inside the actual Minecraft.runTick() -> WorldClient.updateEntities()
boundary. R437 required that real event18 receipt *in addition* to
the older synthetic SourceRuntimePreview positive-path receipt.

R438 removes the latter dependency from the positive field action:
- NativeEvent18ClaimLedger validates the R434 completed phase receipt,
  exact world generation/tick, correct event16/17/18 count, conditional
  event13, live owner, and one-shot monotonicity.
- R435RunTickAgent calls nativeClaimEvent18() on the JNI DLL before
  handing off the source event to the GUI-selected R390 field policy.
- NativeAntiDebuffFieldBridge.applyNativePhaseClaim(...) invokes a
  caller-provided first-party native claimant, checks thread/port and
  module selection, consumes the native phase before any game mutation,
  and reuses the same acknowledged native module policy/field action
  implementation as legacy R393, without calling
  SourceRuntimePreview.observe() for positive admission.
- Native replay and bridge replay fail closed; an unpermitted field
  action is refused before claiming a native phase event.
- The legacy R416/R437 flows still work unchanged when R438 is off;
  older synthetic-source tests remain regression fixtures only.
- R416's outcome log explicitly identifies the R438 source as
  event18=FIRST_PARTY_NATIVE, with original_event18=UNVERIFIED.

The JNI phase claim is a first-party test receipt, NOT a cryptographic
capability and not the original proprietary module callback. This is
integration work in the isolated Forge harness, not a fully operational
standalone injector or a claim that the 66 original modules are complete.

Acceptance:
- .github/workflows/r438-native-owner-field-action.yml
- python3 tools/verify_r438_native_field_action.py --selftest
- C++ CTest r434_candidate_world_tick_owner_event_replay also includes
  R438 C++ claim one-shot, phase mismatch, and retired-owner controls.

The dedicated Windows Java8 workflow compiles all JNI DLLs from the
exact PR head, uses the verified R435/R436 test-only instrumented world,
enables R437 as a prerequisite, and opts in R438. It requires a
C++ claim, Java source handoff, first-party field action, native and
bridge replay rejection, unpermitted denial and world retirement.
