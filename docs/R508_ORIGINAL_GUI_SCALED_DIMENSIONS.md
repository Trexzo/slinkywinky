# R508 — source-bounded GUI dimensions and physical-pixel mapping contract

R507 authenticated the first-party \`axu.a(IIF)V\` draw receipt and
bound each original mouse press/release to an accepted draw sequence.
However, neither the draw nor the pointer source had a verified
**scaled GUI width and height**. A click outside the current resized
window could still reach the next owner tick as a read-only candidate.

R508 binds original-name \`axu.l:I\` and \`axu.m:I\` on the same
source-approved loader and game owner as the R504 first-party screen.
These names match the established 1.8.x obfuscated GuiScreen field
mapping and are verified again by reflection at runtime; a missing
field, wrong type, foreign owner or unknown world/player fails closed.
The disposable Java 8 \`axu\` test fixture has bounded 854x480
defaults; actual vanilla client dimensions continue to come only
from its own initialized \`axu\` instance.

The R507 draw observer now admits a callback only when its GUI
coordinates are inside the current original-screen bounds. Pointer
presses and releases must separately remain inside their real
GuiScreen bounds. A resize between press and release cancels the
candidate. The mounted tick re-reads \`axu.l/m\` and rejects a
candidate whose dimensions have changed since release, without
returning that candidate to the queue.

R508 also ports the **pure** R454 Forge 1.8.9 GUI-cell mapping
contract to Java8 original agent code. Mapping requires independently
supplied physical framebuffer dimensions (320..8192 by 240..8192);
the source GUI size alone does not establish a native WGL viewport.
It uses center-of-cell integer conversion and rejects invalid points
without synthesizing OS input or invoking GL/JNI.

The \`r508_java8_original_gui_scaled_bounds\` CTest checks:
- valid source-drawn click accepted only by the game-owner tick;
- dimension changes between press and release and between release
  and tick are denied;
- out-of-screen press/release is rejected;
- deterministic 2x framebuffer/GUI mapping round-trip matches R454;
- stale screen retirement preserves the successor.

Existing R502–R507 tests and the CI workflow remain in scope.

**Not accepted yet:** actual original Minecraft 1.8.9 physical WGL
framebuffer observation and its context-owner matching; original GL11
native menu paint receipt; unmodified real keyboard/mouse input; JNI
module owner ACK; or all 66 gameplay modules. R508's original-name
fixture is a safe runtime-shape prerequisite, not a finished ClickGUI
renderer or physical input test. All native gameplay actions remain
disabled in the explicitly opted-in six-tick R504 trial.
