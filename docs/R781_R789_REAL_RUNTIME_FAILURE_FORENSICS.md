# R781–R789 — real-client crash triage, exact CI source admission and GL evidence

This is one consolidated GitHub-only hardening patch to the SlinkyWinky
draft PR #5, not a local-user installation or a reconstructed original
commercial GUI.

## Evidence prompting the patch

R765 native C++ JNI Chest plan and Java 8 gate jobs passed. The R780
integrated-world GitHub CI client **actually launched Minecraft 1.8.9**
under Mesa llvmpipe but failed before the new server-side chest-fixture
marker. The preceding CI driver printed only the final Gradle log tail,
which contained the Minecraft crash-report file path but not its
exception stack. Consequently the cause is **not yet established**.
It would be wrong to infer that a real chest rendered or that the
original Slinky module is working.

R733's existing source mutation suite also exposed a false negative:
its source auditor searched the entire remainder of the Gradle file
after the R733 profile rather than only the isolated profile body.
The test could delete the R733 consent check and still find the same
string in a subsequent R738/R766 profile.

R780's source mutation suite similarly lacked the explicit
`runClient` command as an audited requirement. Both defects are
fixed in the source-contract code, not by weakening the tests.

## Actions-compatible, bounded failure evidence

The new `tools/collect_r785_minecraft_forensics.py` records only the
strictly named dummy CI TEMP client directory, its
`crash-reports/*.txt`, recent game/FML logs, and the explicit Gradle
stdout file. It copies at most 32 source files, truncates each file to
6 MiB, and emits a SHA-256 manifest and short exception excerpts. It
rejects ordinary gameDir names and excludes symlinks out of the known
dummy TEMP directory.

Each R733, R738, and R780 CI workflow now runs this collector after
the real-client launch **even when the launch fails** and uploads
evidence for seven days as an Actions artifact. This replaces
unactionable startup timeouts with preserved exact-head crash stacks.

The forensic collector does not assign gameplay acceptance; a failed
process remains failed even if it printed a partial receipt.

## Exact Forge and GL sequence

R781 adds CI-only log markers around the R766 test fixture setup,
R751 GuiScreen admission, R300 source gate and the completion of Forge
initialization. A missing marker identifies where the client stopped.

R784 adds a **CI-only** `ForgeChestEspDebugRenderer.drawVerified`
method. It refuses an empty native R297 ChestPlan, checks OpenGL error
before the draw, calls the existing full diagnostic
`glPushAttrib`/outline/`glPopAttrib` path, then checks OpenGL error
after the restored state. On the R766 path a frame is acknowledged
only when actual drawn row count matches the JNI plan row count and
the OpenGL error witness is zero. It does not assert pixel-level
visibility or the original proprietary palette/box style.

The R780 driver requires that same verified GL row count to match its
positive native receipt. It refuses false visual parity.

## What is still incomplete

The real Minecraft startup crash is **not claimed fixed** until the
new exact-head CI produces and passes genuine runtime acceptance, or
its crash-report artifact identifies the actual blocker. The R733
asset-download failures may be a separate external ForgeGradle HTTP
compatibility problem; they are not attributed to the reconstructed
gameplay code without a matching runtime stack.

The original commercial Slinky GUI, original event-0 subscription,
all 66 native module integrations and cross-client visual parity
are still unverified. Draft PR #5 remains unmerged and the normal
user/peer launch defaults remain unchanged.
