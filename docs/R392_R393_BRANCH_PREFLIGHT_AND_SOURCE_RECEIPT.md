# R392 / R393 — reconciliation preflight and native source-event receipt ownership

**Repository:** Trexzo/slinkywinky, draft PR #2. The GUI PR #1 remains an independent, draft branch. Do not merge either branch as a finished client.

## R392 — source-preserving integration preflight

GitHub's bidirectional branch comparison at the start of this milestone reported that GUI branch `reconstruction/r1-core-fidelity` was 214 commits ahead of the common ancestor and gameplay branch `integration/openslinky-fd9c592-reference` was 661 commits ahead. Comparing their changed-file lists yielded 683 GUI paths, 762 gameplay paths and 56 shared changed paths. These are **potential overlap paths**, not a claim that 56 true merge conflicts exist.

The authoritative conflict check is `tools/r392_branch_preflight.py`, invoked by `.github/workflows/r392-branch-preflight.yml`. It performs:
- `git merge-base` and independently counts commits and net changed paths from each tip;
- `git merge-tree --write-tree --name-only --no-messages` on the two exact tip SHAs;
- a JSON report containing exact conflicting paths, common ancestor, head hashes, and branch-specific changes;
- no checkout, worktree merge, index staging, branch rewrites, pushes or source file replacement.

The script was **locally tested** with synthetic Git repositories for one genuine content conflict and one clean merge, including verification that the worktree and branch refs remained untouched. The production branch preflight's GitHub CI receipt and exact conflict count still need independent verification. Do not treat 56 overlapping paths as confirmed conflict paths.

## R393 — require existing first-party native source event18 receipt

R390 exposed a `NativeAntiDebuffFieldBridge.applyAdmitted` entry accepting an externally asserted boolean. That was too weak as a production action boundary. R393 **replaces** the publicly callable field-action entry with `applyNativeSourceReceipt`, which requires a `SourceRuntimePreview.Receipt` produced by the pre-existing JNI source manager.

The binding now requires all of the following before a game-field write:
- an actual copied native receipt from the existing `LAG_RANGE_TICK` JNI source-event18 policy, with successful native callback count;
- same issuing Java owner thread, local-session permission, positive matching world generation and distinct source world/player tokens;
- strictly advancing source tick, no source-identity drift within an epoch, and no reuse of any consumed receipt;
- canonical Anti Debuff event18 flags, live selected/acknowledged fourth native module state, and matching blindness-effect observation;
- a typed `AntiDebuffFieldActions.Port` that still owns its own actual field and player identity checks.

The source receipt is consumed **before** the native module acknowledgement or Minecraft field-write attempt. A failed or partial write cannot replay an older source tick. Higher generations permit a new source epoch; same-generation world/player replacements are refused.

Java 8 JNI regression: `SprintObservationProbeSmoke.java` now opens the real `SourceRuntimePreview` JNI session, obtains event18 receipts, and verifies permitted mock field mutations, missing receipt refusal, nonlocal refusal, duplicate receipt denial, disabled native module refusal, foreign owner refusal, and retirement. The R204 CMake smoke compiles `SourceRuntimePreview.java` and requires `R393_JAVA8_NATIVE_SOURCE_RECEIPT_TO_FIELDS_PASS`.

The isolated real Minecraft R391 trial has also been updated to obtain a genuine **first-party native source JNI event18 receipt** each phase before requesting the R390 field Port's actual Minecraft writes. Its source world/player tokens and its event18 invocation are **synthetic test inputs**; this is NOT proof that the original commercial Slinky dispatcher called event18 or that the original standalone injector supplied the frame.

## Next critical work, in dependency order

1. Verify native + Java8 JNI + ForgeGradle R391 CI from the final head and inspect failed jobs without weakening refusal tests.
2. Recover the exact R392 three-way conflict list; integrate the 214 missing GUI-side commits with the module branch in a separate reviewed staging integration, preserving both original heads.
3. Prove original source event18 provenance and callback phase on the original supported Minecraft 1.8.9 client, rather than deriving the event number solely from a real game tick and a candidate source bridge.
4. Only then connect Anti Debuff and the remaining verified native owner modules into the authenticated ClickGUI/ArrayList control pipeline. Preview-only catalog registration must never be shown as live gameplay activation.

**No R393 real-client CI or production standalone-injector PASS is claimed here.** No proprietary Slinky or Minecraft binary was added.
