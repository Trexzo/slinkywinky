# R1178–R1186 — original LWJGL queued primary-release cancellation

A bounded source observer formerly allowed an earlier primary-down
candidate to correlate with a later `ave.aw()V` return even after a
separate original queued primary-release event in the same game tick.
R1178 now invalidates an **unconsumed** candidate on a later original
`Mouse.getEventButton()==0` and
`Mouse.getEventButtonState()==false` event.

Both getter orders work. Different buttons, wheel events and
`Mouse.next()==false` do not cancel the left candidate; a new primary
down after release creates a new candidate. Conflicting same-event
getter values still retire the source (R1170).

## Gates

- R1181 executes 1,024 Java 8 sessions with positive and negative
  release order, duplicate releases, non-primary isolation, source
  replay, same-tick new press, and queue end behavior.
- R1183 registers both R1172 (512 sessions) and R1181 as
  **independent Windows JNI-build CTests**, with both Java sources
  added to the existing Java 8 attach-test compilation command.
- R1130 GitHub Actions also compiles and executes the new Java8 smoke.
- R1151 adversarial Python tests mutate the production release
  cancellation, receipt accounting, smoke size and Windows CTest wiring.
- The 66-module fidelity ledger is updated; feature count unchanged.

This is source-only observation. It is not hardware input
attestation, original commercial-module parity, a working No Hit
Delay gameplay action, or a full standalone client acceptance.
No source field write, network packet interception or enabling
of dormant native code occurs. PR #5 remains DRAFT and exact-commit
CI acceptance is pending. No user-side installation.
