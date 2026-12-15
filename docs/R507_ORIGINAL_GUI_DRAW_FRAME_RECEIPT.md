# R507 — source-owned original GuiScreen draw-frame receipt

## Purpose

R506 drains first-party \`axu.a(III)V\` / \`axu.b(III)V\`
mouse press/release candidates on the authenticated original
\`ave.s()V\` game thread. But the trial could take a candidate before
the first-party GuiScreen had ever executed a source-owned draw
callback. R507 closes that narrow provenance hole.

## Implemented

The generated R503 subclass now runs vanilla \`super.a(IIF)V\` before
calling the bounded Java 8 observer
\`OriginalVanillaGuiEventBridge.observedDraw\`. It validates original
screen/world/player identity via the existing \`ThreadLocal\` owner,
then records only one monotonic **source callback** sequence, bounded
mouse coordinates and finite frame partial tick.

Press and release candidates retain their source-draw sequence at
both input edges. The R504/R506 finite original-game tick now calls
\`takeFrameBoundCandidate\`, which consumes a candidate irreversibly
but only accepts it after a valid draw preceded both edges. A draw
between press and release is allowed. Invalid draw inputs revoke the
prior frame and pending/held click. Foreign-thread callbacks, wrong
screen, changed world/player, Escape and a successor GUI remain
non-authoritative. The original source callbacks still call vanilla
super before the observer and do not intercept input.

The Java 8 \`r507_java8_original_gui_draw_frame\` fixture tests
early/no-draw denial, correctly ordered original-named virtual
draw+mouse callbacks, frame sequence propagation to the actual
ASM-weaved game-owner tick, foreign-thread draw denial,
malformed-frame revocation, fresh-draw recovery and successor GUI
preservation. R506 fixtures now include a preceding original-name
draw callback. The dedicated Windows Java 8 workflow includes R507.

## What this does NOT prove

The original GuiScreen draw callback is not the native GL11
\`MenuRenderFrame\` paint receipt. R507 has **no JNI calls**, native
menu drawing, module controls, game settings or gameplay actions.
Synthetic source-shaped fixtures are not a physical mouse or a live
original-Minecraft 1.8.9 runtime acceptance. A separate native
graphics-context owner + actual painted menu receipt, coordinate
mapping and module-owner ACK are still required before real controls
can be enabled.

Do not merge draft PR #5 or claim full 66-module reconstruction
based on these fixtures alone.
