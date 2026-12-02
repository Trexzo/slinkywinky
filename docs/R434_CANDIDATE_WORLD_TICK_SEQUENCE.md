# R434 — owner-fenced candidate world-tick event sequencing

R431/R433 recovered static candidate order: event 16, event 17, native
world-update helper, event 18, then a conditional event 13 rotation path.

This milestone implements a reusable C++ coordinator
\`CandidateWorldTickSequence\` under \`reference_compat/include\` that
advances exactly these phases with an independently supplied callback.
Its owner thread and monotonically increasing world generation/tick ID
reject wrong-thread, stale-generation, repeated, out-of-order and
reentrant event delivery. A world-update callback is executed exactly
between event 17 and 18; failures abort the tick. Event 13 is dispatched
only when the source's is_event_handled(13) gate calls for it.

The \`r434_candidate_world_tick_owner_event_replay\` CTest connects the
coordinator to the existing first-party \`EventReplay\` callback table,
including per-event priority, both conditional event-13 paths, world loss,
recovery, wrong ordering, exceptions and foreign-thread rejection.

IMPORTANT: No original DLL or proprietary sections are included. This
is a first-party *offline* runtime sequencing prerequisite. No Minecraft
JVM or original Slinky injected hook is executed, no gameplay mutation
is performed, and completion of the 66 modules is not implied. The
cleaned-source JNI exception-handling divergence identified in R431
remains explicit; the coordinator fails closed if a supplied callback
throws, rather than claiming exact original exception behavior.
