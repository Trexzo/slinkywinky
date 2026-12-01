# R396 / R397 — merged original-loader recovery and four native GUI owner controls

**Scope:** draft integration PR #4 `integration/r395-gui-gameplay-staging`. PR #1 and PR #2 stay unmerged; the original GUI Sprint-only GL11 fixture is preserved. No production original-client injection or multiplayer behavior is claimed.

## R396: address five failures in R395's initial broad PR checks

Exact original cross-platform CI showed five failed check jobs with **two** root causes:

1. `InstrumentationProbe.java` had a premature `}` after PR #2's source-event observation, leaving PR #1 R258 read-only event8 capture outside the enclosing `try` block. Original agent Java 8 compilation failed on Windows. The merged source now keeps both R358/R370 event18 and R258 event8 inside one fail-closed tick `try/catch`. No client input or network traffic is modified.
2. `MouseQueueOwnerSmoke.java` replayed epoch 7 at the final R322 expiry test, after the R239 flood test had already consumed epoch 7. The actual owner correctly rejects `epoch <= lastEpoch` even after unbind. R396 now **asserts rejection** of the replay and tests stale-heartbeat revocation using fresh epoch 8, preserving the original timeout interval.

The pre-fix PR #4 had passed 113/113 source-merged CTests in an isolated Linux staging worktree, but the above extra Java tests uncovered missing integration coverage. All new behavior must pass the post-fix CI head before claiming completion.

## R397: four genuine native-owner GUI control names

The native Java/JNI first-party owner `SprintObservationProbe` already exposes No Jump Delay, No Slow, Sprint and Anti Debuff. The GUI `module_control_capabilities.hpp` still marked Anti Debuff as preview-only. R397 aligns canonical GUI capability admission with the real four-module owner:

- 67 original source catalog names; 66 native registrations; 4 native JNI owner probes, 3 independent offline policies, **59 preview-only** and 1 unregistered descriptor.
- A generic bounded `module_control_name_in<N>` admits the 4-name native group and retains the 3-name offline group.
- `tests/test_r263_module_control_capabilities.cpp` checks the exact census, canonical name/order and fail-closed unknown/preview classification.
- `tests/test_gui_module_control_handoff.cpp` navigates the actual Visual-tab Anti Debuff focus, publishes a source-sequenced owner snapshot, requests enable/disable, proves a GUI thread cannot acknowledge the request itself, checks the module-owner receipt and independently confirmed ArrayList state.
- The Forge-side `R213NativeSprintBridge` now controls all four canonical modules through the **real** `SprintObservationProbe` JNI session, while retaining its original `request(id, "Sprint", ...)`, `snapshot()` and `Ack` API used by R214. It initializes all four requested states explicitly OFF; has one globally monotonic request ID stream; requires exact native acknowledgements, refuses unknown module names/duplicate IDs, preserves owner-thread affinity, and never treats the GUI preview as a state authority.
- `SprintObservationProbeSmoke.java` tests the real native-owner adapter for all four name/disable pairs, wrong name, request replay, foreign thread, shutdown and legacy Sprint compatibility. `tests/run_r204_sprint_observation_jni.cmake` compiles the actual Java8 adapter with the real native .dll/.so, and requires `R397_JAVA8_FOUR_NATIVE_GUI_OWNER_ACK_PASS`.

### What this does **not** make live

The R214 **physical GL11 painted-source mouse acceptance** remains deliberately focused on Sprint; this milestone does not broaden that untested physical input surface to other controls. R397 enables the shared native-owner name and request contract and validates the Visual source menu handoff separately. The original source hook for Anti Debuff is still not authenticated, and the isolated R391 Forge world trial used synthetic source-event18 test inputs; do not infer 1:1 original gameplay.

## Acceptance

- R396 Java8 loader build and R160 mouse-owner expiry CTests must pass on both Windows and Linux.
- R397 source-merged native C++ capability and GUI handoff CTests must pass.
- R397 real Java8 JNI smoke must contain `R397_JAVA8_FOUR_NATIVE_GUI_OWNER_ACK_PASS`.
- Only after CI is green should the four-name GUI admission contract be considered tested. Full reconstruction remains incomplete.

**Evidence basis:** R395 PR #4 initial failures came from GitHub Actions logs; R396/R397 source revisions are committed but test outcomes must be checked against the final head.
