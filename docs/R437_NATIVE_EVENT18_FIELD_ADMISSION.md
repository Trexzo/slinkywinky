# R437 — first-party JNI event-18 receipt gates the real Anti Debuff field action

R436 (commit 3f47c02b) passed all 10 GitHub workflows. In real
Minecraft 1.8.9, the first-party C++ EventReplay receives event 16/17
before WorldClient.updateEntities(), event 18 after return, and
its owner is retired on the client thread. This is NOT the original
proprietary Slinky client dispatcher.

R437 extends **only the isolated CI opt-in R416/R436 test** so an
Anti Debuff world-field mutation cannot proceed solely from the older
synthetic SourceRuntimePreview receipt. A new
R435RunTickAgent.consumeEvent18ForWorld() bridge uses the authoritative
system-classloader Java agent which already validated the native
event18 post-call JNI result. It checks matching world instance,
Minecraft owner thread, completed native event count and current tick;
then consumes the tick before the field action. An immediate second
attempt must fail. The denial test checks blindness duration and both
portal fields remain unchanged.

Only after the R437 receipt is consumed does the existing R416
NativeAntiDebuffFieldBridge apply its independently selected
first-party JNI Anti Debuff policy and verify actual Minecraft
blindness and portal fields were cleared.

The original R416 source receipt remains **SIMULATED** and the original
commercial dispatcher and injector remain **NOT TESTED**. This additional
gate establishes that a real native first-party event18 happened before
the field action, not that the original Slinky callback or all original
modules were reconstructed.

Reproduction:
- R437 Windows real Forge workflow:
  .github/workflows/r437-native-event18-field-admission.yml
- Source truth verifier:
  python3 tools/verify_r437_event18_field_gate.py --selftest
- C++ R434 native phase CTests remain part of the inherited core suite.

All R437 paths are explicitly gated by
SLINKYWINKY_R437_EVENT18_FIELD_TEST=1, with R416, R435 and R436
required in the disposable local single-player CI session. Ordinary
Forge builds and live clients do not load these test hooks by default.
