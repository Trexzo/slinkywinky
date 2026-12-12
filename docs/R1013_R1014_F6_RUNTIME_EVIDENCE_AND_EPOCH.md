# R1013–R1014: real F6 GUI provenance, original-field transaction and source-epoch fences

This is a continuation on draft PR #5, not a standalone original-client
reconstruction or a release. It does not activate additional modules by default.

## Prior evidence: R1012 exact-head live game success

At commit `3b47d58f905c0dd6e66f21c94f0ca553d613a294`, R750 Actions
run `48225864957` completed all three jobs successfully, including
`actual-os-input-to-forge-render` job `148037294618`. The real Minecraft
1.8.9 CI run, with automated X11 F6 and GUI mouse input, passed the existing
eight-pair No Hurt Cam field restoration acceptance and restored the stock
vanilla F6 Twitch streaming binding. It was automated operating-system input,
not human physical input. The original standalone Slinky renderer is UNVERIFIED.

## Integrated batch

**R1013 real runtime source protections**

- The original Forge GUI click callback now rejects an obsolete `generation`
  captured by a screen in an earlier world/input epoch, even if its world,
  player and movement references happen to look unchanged at click time.
- The CI-only Twitch F6-key lease explicitly confirms the registered trial
  binding is still F6, both immediately after registration and when the
  original vanilla binding is restored. Unknown writers fail closed.
- The CI OS hotkey acquisition has a bounded 1,600-client-tick admission
  watchdog. Failure closes the source rather than looping forever.

**R1013 strict actual-game log evidence**

- `tools/verify_r1013_x11_evidence.py` runs on the *real game log* before
  the preexisting inline acceptance checker can emit its PASS marker.
- It requires one ordered sequence of F6 release, local-world readiness,
  LWJGL key, genuine Minecraft GuiScreen callback, vanilla F6 restoration
  and final eight-frame Forge-only receipt.
- It parses exactly eight distinct render START/END pairs, checks their
  order, requires `Integer.MAX_VALUE` field ownership from the initial
  write through the final frame, and verifies that the field value restored
  in both independent completion witnesses equals the initial value.
- Duplicate receipts, wrong source, missing restoration, a foreign writer,
  a simulated button path, a failed/aborted trial, or a claim that human
  input or the original commercial renderer was verified all fail closed.

**R1014 executable regression and source guards**

- 22 adversarial Python log-fixture tests (run locally before GitHub push).
- 7 source-admission mutation cases, including generation replays, F6
  remapping, unbounded keyboard admission and bypassed CI verification.
- The existing R750 workflow includes both suites, with dependency changes
  in its path triggers. This is in addition to the preexisting real Forge,
  Java8 and legacy source suites.

## Acceptance and remaining limits

The new exact-head GitHub Actions run must pass independently after the
commit; source and synthetic-fixture tests alone are not game acceptance.

This is a **Forge 1.8.9 experimental field-action path**. It does NOT prove
the original SlinkyWinky event dispatcher, original commercial render pixels,
physical human input, original standalone native GUI, or all 66 target
modules. PR #5 remains DRAFT and unmerged, and no installation is needed.
