# R1187–R1195 — Windows CI YAML repair and original mouse topology

## A confirmed configuration defect

The Windows injectable agent workflow had an unquoted colon in its
R583 step name, which is invalid YAML plain-scalar syntax. GitHub's
workflow runs showed failure **before job creation**, with zero jobs
available; this identifies a workflow-configuration failure, not
evidence of a C++ compilation failure. The affected step name is now
quoted. Independent Python regression tests reject the old malformed
case. The new isolated R1187 source-only workflow is triggered on
changes and does not require the broken Windows workflow to run.

## Original Minecraft 1.8.9 input topology

The previous R1156 shadow weaver copies original LWJGL `Mouse.next`,
button and button-state returns from **one method**, `ave.s()V`.
The pinned R526/R527 original code also has a *separate* event-value
handler `axu.k()V`. A successful GUI handler audit cannot satisfy
a required direct `ave.s()V` event button/state callsite count.

The original-JAR auditor now independently counts button/state reads
inside the pinned `axu.k()V` GUI handler and compares them with
the actual direct `ave.s()V` counts. A missing callsite is reported
as a blocked single-method shadow source, **not** silently inferred
from the other original class. The existing original loaded-class
R527 attestation must precede any future two-class runtime weaving.

This batch **does not enable** two-class runtime instrumentation,
physical-input claims, the dormant original No Hit Delay cooldown
writer, packet interception or original standalone GUI activation.

## Verification

- R1187 added six workflow parsing test cases and six source-topology
  assertions/mutation cases, independently scheduled via GitHub CI.
- R526 original pinned Minecraft JAR scan now has a distinct, positive
  GUI handler source receipt. The original source SHA-1, GUI event
  chain and no-game-action boundary remain unchanged.
- Windows Native Attach exact-commit execution is **pending** until
  GitHub starts a new valid workflow. A job that has no steps is
  not a C++ test result.

PR #5 stays **DRAFT**. Full 66-module reconstruction and original
standalone parity remain incomplete. No local installation is required.
