# R435 — isolated Minecraft 1.8.9 runTick WorldClient callsite

R431/R433 recovered static candidate event 16 → 17 → world-update →
18 → conditional 13. R434 implemented an offline owner-thread event
coordinator. R435 tests the exact Minecraft 1.8.9 invocation boundary
inside the existing R416 isolated single-player native-JNI owner harness.

An explicitly CI-gated Java 8 -javaagent examines class
net/minecraft/client/Minecraft, method runTick() / func_71407_l()V
and exactly one invocation of
WorldClient.updateEntities() / func_72939_s()V.
It inserts only two System.out.println markers, immediately before
and after the invocation. No player fields, network packets, input,
gameplay modules, original DLL or third-party source are modified.

A separate Java agent jar is built only when R435 opt-in is set;
other Forge profiles remain dormant. The real Windows CI runs the existing
R416 GUI-selected same JNI owner, actual local world and its SIMULATED
native event18 field action while recording runTick pre/post pairs.
The log gate preserves the original_injector=NOT_TESTED label.
If this CI run fails, source inspection alone is not a live pass.

CI: .github/workflows/r435-real-world-callsite.yml
Negative tests: python3 tools/verify_r435_world_callsite.py --selftest

This is not the original Slinky injection mechanism. Bytecode modification
is limited to printing read-only evidence in a disposable CI VM. It does
not prove native event dispatch, original JNI timing or 66 modules parity.
