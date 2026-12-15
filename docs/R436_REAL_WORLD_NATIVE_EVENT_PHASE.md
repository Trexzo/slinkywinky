# R436 — actual Minecraft runTick boundary into native C++ EventReplay

R435 proved the Minecraft 1.8.9 Minecraft.runTick ->
WorldClient.updateEntities invocation in an isolated Windows
Forge/Java8 singleplayer test. R436 adds a separately compiled
test-only JNI library receiving both sides of that invocation and
driving the R434 CandidateWorldTickSequence plus first-party
EventReplay callbacks.

The R435 opt-in agent, additionally gated by
SLINKYWINKY_R436_PHASE_TEST=1, loads the exact-checkout
slinkywinky_r436_phase.dll. Java beforeWorldUpdate checks the real
Minecraft client thread and world identity; nativeBeginWorldUpdate
dispatches EventReplay slots 16 and 17 and marks the world update as
in progress. Only after the actual WorldClient.updateEntities returns
does nativeCompleteWorldUpdate transition to event 18 and check the
conditional event 13 gate. In this test, a registered observer in
slot 13 causes the candidate's branch to SKIP event13 dispatch.
No game mutation or original private callback runs in this phase DLL.

R416's separate preexisting Anti Debuff JNI owner remains GUI-selected,
and its actual-world field action is still identified as event18=SIMULATED.
Its closing path retires the R436 phase JNI receiver on the same
Minecraft client thread and no JNI phases are allowed after retirement;
Minecraft can still finish remaining vanilla runTick calls.

Acceptance: .github/workflows/r436-real-native-world-phase.yml,
a Windows Java8 exact-source JNI build and disposable single-player game
launch, plus negative-control trace parser
tools/verify_r436_real_world_phase.py. The R434 CTest now exercises
separate begin_world_update/complete_world_update calls, wrong threads
and invalid early event18 delivery.

This is live first-party Java->C++ callback execution at an authenticated
Minecraft callsite, NOT an original Slinky injected hook, original native
module-list functionality, complete 66-module implementation, or
standalone injector acceptance.
