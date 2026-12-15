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

## R435.3 real Windows CI observation and parser correction

The exact Windows Forge 1.8.9 job at commit a5a22d1d compiled the
Java agent, emitted R435_EXACT_RUN_TICK_WORLD_UPDATE_CALLSITE_WOVEN,
and printed **seven alternating callsite pre/post pairs** attributed
by Minecraft's own log to the **Client thread** and
net.minecraft.client.Minecraft:runTick:2089. The same run emitted
R416_REAL_SINGLEPLAYER_WORLD_READY, then the JNI field-action
receipt R416_SAME_JNI_OWNER_REAL_FIELDS_PASS with event18=SIMULATED,
then R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS and BUILD SUCCESSFUL.

Three callsite pairs occurred after the harness requested shutdown
from a Forge client-tick callback, while the surrounding vanilla
runTick was completing; that is not proof of stale JNI ownership.
The initial parser incorrectly required all runTick callsites to be
before that callback's shutdown log. R435.3 instead requires the
actual Minecraft:runTick client-thread origin, balanced pre/post
events, legitimate JNI world-action evidence within the callsite
interval, and no markers after Gradle success. It does not silently
relabel a simulated event as original native event delivery.

The prior failed workflow was an evidence-parser false negative, not
a failed ASM weave or game launch. New exact-head CI must confirm
the corrected acceptance before calling R435 entirely green.
