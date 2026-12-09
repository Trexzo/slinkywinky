# R790–R820 — original client Forge CI recovery: exact R300 owner + real X11 focus + render phase evidence

**Single combined GitHub-only patch on draft PR #5.** It does not merge a client,
install anything locally, or claim that all 66 original SlinkyWinky modules work.

## Grounded failures, not guesses

The exact R789-head GitHub Actions outcomes were 27 successes and three
failures. R765, R727, R789 and the standalone Forge JAR build passed.
The three failing workflows were the *real-client* R733, R738, R780 jobs.

### R780 Chest ESP

An uploaded actual `crash-2026-12-09_01.34.34-client.txt` identified:
`java.lang.IllegalStateException: R300 TEMP-only read-only admission denied`
at ForgePreview initialize. This is a startup admission failure, not a C++
ChestPlan failure, JNI rendering failure or blocked video display. R766
never placed its one test-fixture chest.

**R790** adds an independently consented, exact canonical-gameDir gate
exclusively for the R766 CI profile. It requires the GitHub Actions
environment, `SLINKYWINKY_R751_CHEST_GUI=1`, active R766 property, a
single canonical direct JVM TEMP child named
`slinkywinky-r303-independent-forge-R766CI`, the distinct
`R303Offline` identity, Sprint read-only observation, the R300/R301
native source owners, R303 isolated world and R751 GUI, and no
overlapping gameplay modules. It returns a specific reason code on
refusal. It is not a general R300 bypass: all ordinary/local and
historical R300–R307 profiles still use the unchanged original gate.

**R795** adds executable Java8 tests of the exact approved CI profile
and 15 refusal cases (wrong user, missing consent/CI/native owner,
overlap, wrong TEMP root, nested/different folder, missing directory).
It is wired into the main CMake Java8 regression collection and
a dedicated R820 GitHub workflow.

### R733 No Hurt Cam

The genuine Minecraft 1.8.9 integrated-world test opened its real
`GuiScreen`, activated a CI-simulated button, then logged
`R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL` with
`frameStarts=1 frameEnds=0`. The old log carried only the exception
**class**, not its stage, message or stack, so it did not establish
whether the source was a stolen MAX field, a failed START/END pair or
a world identity change.

**R799** adds actual source-phase checkpoints, the original field
value before the MAX sentinel, the readback after the write, per-START
and per-END receipts, and the original full exception stack on a
CI-only failure. The write and restore authority has NOT been relaxed.
Until the next complete real-client run proves eight pairs and a
confirmed old-value restoration, R733 is **not accepted**.

### R738 external X11 F6

The actual Xvfb run started Minecraft, created a singleplayer world
and logged in, but never emitted its gameplay input-ready marker.
The integrated server was observed saving and pausing. The former
shell sequence blocked on readiness **before** focusing the actual
LWJGL X11 window.

**R801** moves real X11 window focus before the ready witness and
F6 key delivery. It disables `pauseOnLostFocus` only for separately
consented test clients R733/R738/R766; the usual/manual profile
settings are unaffected. A bounded readiness diagnostic rejects a
stalled virtual GUI. R780 also focuses its real window after its
R303 integrated-world launch and before demanding native Chest
rows/receipt. The R750 and R780 source audits now assert those
paths; R815 adds adversarial source tests and R820 compiles/runs
the exact Java8 isolation contract.

## Acceptance and nonclaims

Any real-client CI failure remains a failure. The prior R785 collector
preserves the full Minecraft crash report, source markers, and SHA-256
manifest for each failed R733/R738/R780 run. The new CI executes those
three real-game paths independently, without a local user installation.

**No exact-head real-client results exist at authoring time.** Neither
Chest ESP pixel fidelity nor the commercial SlinkyWinky event-0,
renderer callback, native UI control, default toggles, or the remaining
66-module behavior has been authenticated. Draft PR #5 stays unmerged.
