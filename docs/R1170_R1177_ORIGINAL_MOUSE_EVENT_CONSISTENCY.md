# R1170–R1177 — exact original queued mouse event consistency

Scope: **read-only, opt-in original Minecraft 1.8.9 source observation.**
The existing SHA-pinned `ave.s()V` ASM5 weaver copies original LWJGL2
`next`, `getEventButton`, and `getEventButtonState` return values. It
does not call an additional Mouse poll, cancel an event, rewrite a click,
change game memory, or enable the native No Hit Delay module.

## Correctness issue

The earlier R1151 source observer accepted the first primary down value,
but a later **contradictory value from the same queue event** could leave
that press candidate reusable until `ave.aw()V` returned. A source
observation with contradictory data must not be trusted. R1170 treats
conflicting repeated `button` or `state` observations as an irreversible
source-owner retirement; identical repeated values remain permitted.
Every new `Mouse.next(true)` event resets the two local value-known flags.
It preserves the previously established per-tick, per-press one-use fence.

## Added executable evidence

- R1172 Java 8 runs **512** source-shaped finite sessions, verifies both
  getter orders, same-value repeat tolerance, new event separation, same
  tick replay refusal, and old-tick denial.
- Four independent source-shaped contradictory button/state cases assert
  permanent retirement, including reversals **before** a candidate and
  after a candidate.
- Adversarial Python source guards mutate each new production condition,
  the event-reset semantics, the Java 8 session count and the workflow
  execution hook. The existing original C++ shadow source audits remain.
- The R1130 GitHub Actions workflow compiles and executes the new Java 8
  R1172 smoke in addition to the prior R1153 and R1154 ASM5 tests.

## Acceptance boundary

Passing this batch proves source-observer consistency in disposable
Java 8 fixtures only. It does **not** prove an unmodified original game
runtime, authenticated physical mouse input, original third-party SlinkyWinky
client settings, C++ gameplay activation, original cooldown field writes or
all 66 modules. No user-side installation. Leave PR #5 DRAFT.

**CI status on creation: PENDING**, until exact-commit GitHub Actions finish.
