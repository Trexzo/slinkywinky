# R821–R850 — actual Minecraft X11 script recovery and executable receipt tests

**GitHub-only combined batch on draft PR #5; no user installation.**

## Grounded CI results (commit `8be838ba`)

- **R733 passed:** GitHub Actions run `48207016371` executed Minecraft
  1.8.9 with an actual integrated world. The real Forge GUI action
  was admitted using the separately isolated, CI-simulated button callback.
  R799 logged eight source-ordered `RenderTick.START` sentinel writes
  (`maxHurtTime = 2147483647`) and eight `RenderTick.END` readbacks,
  followed by restoration to the initial value `0`.
  The final R733 process exited successfully. **The callback was not a
  physical mouse click and does not attest commercial SlinkyWinky renderer
  or native module registration.**
- **R780 failed at the shell-driver focus message:** run `48207016182`
  passed the exact R790 canonical R300 isolated-source admission, finished
  Forge initialization, requested its local world and found/focused
  the genuine Minecraft LWJGL X11 window. Then line 57 attempted to execute
  the text `window=4194307 automatedOsInput=1 physicalInputVerified=0`
  as a shell command, returning exit **127**. The previously rejected
  R300 gate was actually repaired. The chest fixture, real native
  ChestPlan and GL rendering were not tested by this run.
- **R750 failed identically:** run `48207016233` reached the actual
  Minecraft local world and real X11 window, but the same split echo in
  the F6 focus driver exited 127 before reaching OS keyboard input.
- **R820 passed:** both the exact-source audit and 15-negative-case
  Java 8 native-world gate smoke tests passed.

## Execution fixes

Both R738 and R780 drivers now emit their R801 focus witness through
one atomic `printf` statement with a single argument, rather than a
split `echo` where the second quoted line was treated as a command.

The R780 inline acceptance verifier had an over-escaped
`glError=0 verifiedGlRows` regular expression; the actual native
row witness had the same risk. Both now match real decimal digit
counts, rejecting zero rows and GL-vs-JNI mismatches.

The R738 inline verifier is tightened to require eight ordered
`R799_REAL_FORGE_RENDER_START_SENTINEL` and
`R799_REAL_FORGE_RENDER_END_CONFIRMED` receipts from the original
Forge event path, not just a single final `frames=8` claim.

## Executable tests and preflight

`tests/test_r842_x11_driver_exec.py` extracts and runs the **actual**
Python log-verifier code embedded inside both shell drivers with
synthetic positive and adversarial game logs. It checks valid nonempty
R780 native rows and GL witnesses, falsified/zero/mismatching row
counts, missing or reordered GUI input receipts, R738 incomplete frame
pairs, and false human click claims. It also checks the actual driver
file passes `bash -n`, rejects the split multiline echo regression,
and requires real X11 window focus before gameplay readiness and OS key
events.

`tests/test_r850_workflow_preflight_source.py` verifies that the
R738 and R780 real-client jobs execute this test and Bash syntax checks
*before* any expensive Java/ForgeGradle/native build. The new standalone
R850 CI workflow executes both suites quickly; the R820 source gate
also executes them.

## Limits

These tests validate log parsing and shell source, **not** actual
Minecraft screenshots, human interactions or commercial original
module parity. The real R738 X11 mouse path and real R780 nonempty
Chest ESP GL path must pass on the new exact commit. No original
66-module completion is claimed; draft PR #5 remains unmerged.
