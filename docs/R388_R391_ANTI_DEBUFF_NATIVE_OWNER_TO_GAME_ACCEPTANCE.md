# R388–R391: Anti Debuff source event 18 — shared owner to real local field trial

**Repository:** Trexzo/slinkywinky, draft PR #2 (`integration/openslinky-fd9c592-reference`).
**Scope:** first-party native C++ module-state owner, Java 8 JNI, opt-in field action,
and a separate ForgeGradle Minecraft 1.8.9 singleplayer *test*. This document
does not certify original Slinky dispatcher timing, standalone injected client,
online behavior, ClickGUI parity, or a finished 66-module reconstruction.

## What changed (not duplicated)
- R388 expands the existing `SprintObservationPreview` / `ModuleExecutionBridge`
  owner from three to four canonical registrations: No Jump Delay, No Slow,
  Sprint and **Anti Debuff**. Anti Debuff is Visual/category 2, native event
  18, priority 0. Its blindness and nausea decisions are sourced from the
  existing `AntiDebuffController`; no second copy of this policy exists.
- R388 adds owner-only settings, an event-authentication assertion input,
  generation/clock admission, world-selection persistence, and four-row
  `expanded_control_states()`. Existing three-row `control_states()`
  and R211–R224 JNI 9/15-float results are intentionally unchanged.
- R389 exposes an **opt-in** 17-float JNI result: first fifteen legacy fields,
  then whether native policy proposed clearing blindness duration and both
  portal-distortion fields. The five-int event context explicitly marks
  source event 18 and an external authentication assertion; neither JNI nor
  this document pretends to recover the original event dispatcher.
- R390 adds `NativeAntiDebuffFieldBridge`. It refuses the field-action request
  without separate event-18 and local-session permission, a selected native
  module, a live acknowledged generation, consistent potion observation,
  and correct owner thread. The allowed native proposals are delivered to
  the preexisting R382 `AntiDebuffFieldActions` with its real typed Port.
  There is no automatic hook or module activation in ordinary Forge.
- R391 adds an isolated ForgeGradle development-client trial using the same
  source-built `slinkywinky_jni` and the real
  `ForgeAntiDebuffFieldPort`. It exercises enabled both settings, blindness
  only, nausea only, then refused unauthenticated, nonlocal and disabled
  phases. The trial's event-18 admission is **simulated** at the Forge client
  tick: real JVM, JNI, C++ policy and Minecraft field effects do NOT prove
  original binary callback ordering.

## Acceptance matrix

| Proof | Source/test | Scope |
|---|---|---|
| Four native selections and owner lifecycle | `reference_compat/tests/test_r388_anti_debuff_owner.cpp`; `r388_native_anti_debuff_authoritative_owner` | Native C++ (no Minecraft) |
| Java 8 → JNI → same C++ owner | `SprintObservationProbeSmoke.java`; `r204_java8_native_sprint_observation_roundtrip` | JNI real; game state synthetic |
| Native ACK → scoped Java field-action Port | `SprintObservationProbeSmoke.java`, R390 mock Port | Actual disposable Java object writes, not Minecraft |
| Native ACK → actual Minecraft 1.8.9 player fields | `.github/workflows/r391-real-forge-native-anti-debuff.yml` | Opt-in isolated Forge CI, **pending verification** |
| Original event-18 dispatch and full injected-runtime GUI | No passing test | **Incomplete** |

The R391 workflow compiles `slinkywinky_jni` from the exact checkout;
builds and executes R388 and R390 regressions; launches a TEMP-only flat
world as `R391Offline`; requires ordered positive field receipts, refusal
receipts and clean shutdown. Its receipt explicitly declares
`event18=SIMULATED` and `originalInjector=NOT_TESTED`.

## No premature integration or status inflation

Do not change PR #1's `module_control_capabilities.hpp` to call Anti Debuff
native request-capable based solely on these tests. The GUI's authoritative
request/ack path and ArrayList still need a genuine four-module adapter and
in-game click/keyboard ownership acceptance. PR #1 and PR #2 remain separate,
draft and unmerged.

Do not count R388–R391 as new original binary callback subscriptions or as
full source-equivalent module parity: this is integration of an already
modeled event-18 policy and an already verified Java field adapter.

## Required next gate

Verify the final head's native/JNI and real Forge jobs, inspect failures rather
than weakening acceptance, then separately prove the original event18 owner
and hook phase. Only then enable the guarded GUI state for Anti Debuff, validate
settings and lifecycle through the actual GUI and source-backed owner, and
decide whether the standalone loader is safe to release. This development
branch must not be merged as a finished client.
