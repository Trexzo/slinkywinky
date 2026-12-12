# R911–R945 — repair F4 X11 acceptance tests, safely recover official 1.8 Minecraft assets

One GitHub-only, exact-commit continuation of the SlinkyWinky draft PR #5.
No normal game profile, user JVM, original commercial injector or original
module lifecycle is modified. R733's eight-frame real Forge No Hurt Cam
trial was previously accepted; **all 66 original modules are not reconstructed**.

## Grounded CI failures from R910

The exact R910 head `4c5e66c3` recorded **28 passed workflows and five
failed**. The source contracts, CMake native Chest plan, Java8 Item TEMP
admission, R733 real Minecraft eight-frame callback and the separate
Minecraft Forge JAR build passed.

**R820/R850/R750/R780:** The R842 source test was adjusted to support
both F6 and F4, but `verify_focus_source(profile,source)` still had
`press=source.find("xdotool keydown --clearmodifiers F6")`. When invoked
for R780 it incorrectly compared the F4 focus-grab against a nonexistent
F6 command. Every positive Chest log test failed *before Minecraft
launched*, and no new actual F4 visual/game acceptance was established.

**R875 Item ESP:** The updated R880 Java8 exact TEMP gate passed
(16 denial cases). A genuine same-commit native C++ JNI build passed,
but the 1.8.9 test did not reach
`R861_REAL_ITEM_CI_SOURCE_GATE_PASS` before its startup watchdog
expired. The Gradle log showed many repeated `HTTP 400` responses
from the obsolete
`http://resources.download.minecraft.net/<hash>` endpoint.
ForgeGradle 2.1 hardcodes the old HTTP endpoint for asset downloads.
This is a runtime asset acquisition blocker, **not an accepted
native ItemDraw/GL result**.

## R920 — correct source tests without loosening game acceptance

R842 now uses the selected profile's key `F6` or `F4` consistently
for raw driver source order checks. Its existing rules still require
a distinct X11 in-game focus-grab, real keyboard keydown/keyup and one
separate physical-event left-button press on the actual Forge
`GuiScreen`. No mocked keyboard, direct native module enable or
synthetic GUI acceptance is introduced.

The actual R750 and R780 CI workflows retain the normal 8/64-frame
gameplay gates; positive synthetic log fixtures only check the
acceptance parsers and do not establish live acceptance.

## R925–R940 — bounded official HTTPS asset recovery

ForgeGradle 2.1 can fail or indefinitely retry old plain-HTTP
Mojang sound assets. The known Minecraft 1.8.9 version metadata
specifies the *1.8* asset index, length **94,650 bytes** and SHA-1
`e264980ad255aad2174cbe4d674c102474ae5202`, with a
declared **114,708,537-byte** asset object total.

`tools/prefetch_r925_minecraft189_assets.py`:

- Runs only when `GITHUB_ACTIONS=true`,
  `SLINKYWINKY_R861_ITEM_CI=1` and the target equals the
  canonical ForgeGradle asset cache directory in
  `$GRADLE_USER_HOME/caches/minecraft/assets`.
- Fetches only the pinned Mojang HTTPS asset index and its referenced
  `https://resources.download.minecraft.net/<first-two>/<sha1>`
  objects; rejects redirects to other or plaintext hosts.
- Checks the exact index SHA-1 and size, each object's declared size
  and SHA-1, caps counts, total size, workers and individual files,
  and writes via atomic temporary-file replacement. It also checks
  existing objects, redownloading corrupt cached files.
- Does not use any third-party mirror, bypass TLS, edit Minecraft
  worlds, modify release artifacts or claim original graphical parity.

R927 has offline, executable network-free positive/negative tests for
index tampering, malformed hashes, object corruption, path boundaries,
concurrent worker limits, HTTPS-host restrictions and atomic cache
writes. R940 independently audits the source, scope, command order
and CI-only admission with mutation tests.

Only the R875 real Item ESP workflow runs the **actual bounded**
preloader (240-second timeout, 16 workers), *before* JNI build and
Minecraft startup. This avoids unnecessary downloads for unrelated
real-game CI jobs. If the official asset CDN cannot serve the pinned
files, that CI job fails explicitly rather than calling graphics
accepted.

## R945 fast preflight

The dedicated R945 job executes syntax checks, source audits and
R927/R940/R842 executable tests before expensive game acceptance.
R875 also runs R927/R940 fast source tests and preserves its dependency
on native/game-source acceptance. No test can substitute for the
existing real Forge client running the complete JNI Item ESP to
64 nonempty GL frames.

## Still open

The next exact-head R750 X11 No Hurt Cam and R780 Chest GUI runs
must actually deliver F6/F4 through LWJGL and reach original
Forge-render receipts. R875 must pass HTTPS asset acquisition,
spawn a real 3-diamond `EntityItem` on its integrated server,
observe positive R298 C++ JNI rows and submit 64 verified GL frames.
No original SlinkyWinky event-18 semantics, commercial renderer
pixels, persistent toggles, user-local installation or
original-client 66-module fidelity has been verified here.
Draft PR #5 remains unmerged.
