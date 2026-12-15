# R511 — exact native GL11 painted-row receipts on original GuiScreen

R510 safely invoked the existing native GL11 bounded preview from a
source-authenticated original Minecraft 1.8.9 \`axu\` draw callback.
Its successful WGL paint receipt did **not** identify the actual
module rows drawn, preventing reliable future mouse hit testing.

R511 adds \`BoundedPaintedRowReceipt\` to the SAME
\`WglMenuOverlayHost\` draw. The native host constructs exactly one
\`MenuRenderFrame\`, draws it through the real GL11 renderer, and
extracts a maximum of eight non-overlapping, fully visible module-row
rectangles from that **same** frame using the existing
\`menu_panel_geometry\`, \`menu_module_card_rect\` and
\`hit_test_menu\` geometry contract.

The new native JNI \`nativeDrawBoundedRowReceipt\` returns the copied
rows only if painting succeeded, the host closed on the owner thread
and the existing WGL context/DC, viewport, GL matrix mode, stack
depths, and GL color remain unchanged. Output is a fixed 45-integer
schema: \`[version=1, count, tab, physicalWidth, physicalHeight,
(catalogIndex,left,top,right,bottom)*8]\`. No pointers, strings,
game objects, operator input or module state cross this boundary.

The original GUI's Java 8 bridge accepts an R511 \`RowPainter\` only
in a separate mode, copies the native data into the owner-bound
R509/R510 frame lease, validates entire bounds/order/overlap and
unpainted tail, and clears all rows on new draw or invalidation.
The next source-owned \`ave.s\` tick may classify a released
left-button gesture ONLY when both GUI-cell coordinates map into
the SAME painted physical row, under the same draw sequence, GUI
dimensions and WGL context. It records only the catalog index
and matched/denied counters. It does NOT send any module request.

The explicit mode is
\`minecraft-original-guiscreen-rows-r511|ABSOLUTE_CANONICAL_slinkywinky_jni.dll\`.
Java Attach option:
\`attach PID ABSOLUTE_slinkywinky_agent.dll --original-gui-painted-rows=6\`.
This requires all of R510's separate environment consents and
\`SLINKYWINKY_ORIGINAL_GUI_PAINTED_ROWS=1\`. The usual Minecraft
PID/source gates apply; the synthetic Attach-test bypass is denied.
R504 and R509 remain unchanged. R511 still ends within six owner
ticks and demands verified restored original method bytes.

Test coverage: new native cross-platform C++ geometry regression,
four disposable Java 8 first-party GUI callback paths (valid,
forged row, missing paint, changed WGL owner), plus R502-R510
existing tests. These fixtures use fake native calls: they are
**not** a live Minecraft acceptance. The native GL11 renderer itself
is separately built in the existing Windows JNI workflow.

**Remaining gates:** source-native module-state publications and
authentic per-row Toggle hit kinds, genuine physical foreground
LWJGL input ownership and click delivery, native module-owner
request and ACK on the game owner, configuration persistence, robust
long-lived lifecycle and live game testing across modules. Painted
row metadata is deliberately NOT a module authorization token;
the user-visible preview remains noninteractive for gameplay.
