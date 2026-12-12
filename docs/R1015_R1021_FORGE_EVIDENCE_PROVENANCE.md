# R1015–R1021 — real Forge log provenance and cross-module live evidence

Continuation of [draft PR #5](https://github.com/Trexzo/slinkywinky/pull/5).
No user-side installation, production-server action or original standalone client
release is performed. This is a consolidated, source/CI-focused batch.

## Exact previous R1014 CI outcome

Commit `7c349432cceeca0363b14fa4f8eca1e48e835feb` completed
**34/35 workflows successfully**. The sole failed workflow was R750's
real-client X11/No Hurt Cam acceptance job. Its actual Minecraft
run reached the hotkey, genuine Forge GUI action, all eight render
START/END pairs, vanilla Twitch F6 restoration, and the final pass receipt.
The new independent Python verifier rejected the file with
`R1013_REAL_CLIENT_EVIDENCE_FAIL expected exactly one receipt:
R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED` because it searched for a
bare receipt at the beginning of each line.

The downloaded R785 artifact shows the actual game log line format:
`[04:15:38] [Client thread/INFO]:
[dev.slinkywinky.forge.ForgeR717NoHurtCamGuiTrial:<init>:123]:
R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED ...`.
The original R1013 source tests used bare synthetic receipts; that was
an incorrect test-fixture assumption. The fix is NOT to weaken
the verifier to raw substring matching.

## R1015: authentic Minecraft source framing on F6

- `verify_r1013_x11_evidence.py` now parses exact Forge 1.8.9
  `[Client thread/INFO]` timestamp, qualified class, callback method
  and source-line prefix. Method names containing numbers (e.g.
  `restoreR990VanillaStreamF6`) are supported.
- Each required receipt is bound to the proper Java emitting method
  (`<init>`, `onClientTick`, `armFromRealGui`,
  `GuiScreen.actionPerformed`, `onRenderTick`,
  or `restoreR990VanillaStreamF6`). Bare Gradle echo
  strings, wrong source threads or counterfeit callbacks are refused.
- The previous exact eight-frame, monotonic MAX-sentinel,
  original game-field restoration, F6 lease, GUI, and physical/original
  fidelity refusal rules remain in force.
- The offline F6 suite now uses real-format Forge-prefixed
  receipt fixtures and tests fake class/method/thread/logger/line numbers.
  Fixture tests do not establish original commercial runtime parity.

## R1016–R1020: independent live Chest and Item ESP provenance

Historical R1014 successful real-client evidence was inspected directly:

- Chest ESP R780 actual integrated server placed one chest. A
  first-party R297 JNI planner produced positive native rows; a real
  automated X11 F4 and GuiScreen action led to 64 real GL frames
  and `glError=0`. The output is a CI experimental Forge renderer,
  not authenticated original SlinkyWinky overlay pixels.
- Item ESP R875 actual integrated server spawned one stack of three
  diamonds. First-party R298 native C++ JNI observed the dropped item
  with `maxQuantity=3`, leading to 64 GL frames with `glError=0`.
  It does not validate original count-label font or event-18 dispatch.

New `verify_r1016_esp_receipts.py` validates the actual Forge log
prefix, correct `Client thread` vs `Server thread`, emitting
class/method, unique ordered receipts, real fixture and read-only
module writes, matching nonzero JNI/GL rows, native R297/R298
identity, exact stack quantity three, 64-frame completion, and
explicit unverified original-client and physical-input claims.

Both R780 and R875 drivers run this independent verifier on their
finished *real game stdout*, before their historical inlined receipt
checks can print PASS. Both workflows register the test suite as a
source/CI dependency so a reverted source check cannot silently
reuse a stale pass.

## R1021: cross-profile regression and CI wires

- Additional adversarial regression cases reject duplicate, reordered,
  foreign-world-thread, synthetic, cross-profile and false
  original-client source records.
- Static mutation tests require exactly one strict live verifier
  in each driver and its GitHub Actions source job; F6 retains strict
  authenticated source-prefix validation.
- All existing original GUI admission rules and original 66-module
  incompleteness gates are preserved.

## Status and honesty boundary

The **previous** R1014 head had 34 passing workflows; its verifier
failure is now analyzed and patched. This new combined commit must
pass its own exact-head GitHub Actions before any acceptance claim.
None of this proves the private original standalone Slinky event
dispatcher, a physical human input sequence, original screen pixels,
or parity for all 66 target gameplay modules. PR #5 remains
**DRAFT and unmerged**.
