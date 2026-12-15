# R514 — actual disabled native Sprint owner joined to one painted original GuiScreen GL11 frame

The original-client R513 mode reads one actual source game tick into the
existing native C++ \`ObservationRuntime\`, which owns the R467/R468
\`OriginalSprintDisabledOwnerBridge\`. R512 independently painted a
bounded original GUI preview, but neither an opaque owner handle nor
authoritative native state was linked to the GL11-painted frame.

R514 adds a separately consented, six-owner-tick original-game
diagnostic. After SHA/source admission, an original \`ave.s\` client tick
opens the R504 first-party \`axu\` subclass, checks in-world world/player
identity and obtains real native Sprint owner state via the existing JNI
zero-action observation. The actual original GUI draw callback now
calls a **new JNI single-frame read-only receipt function**:

\`RendererWglEvidence.nativeDrawBoundedNativeOwnerReceipt\`

It receives the *opaque handle* of the existing native observation
context and exact expected native source tick/world generation.
The native code independently reads actual C++ source and module-owner
state from that handle, requiring world/player ready, original GUI
present, Sprint source bits coherent, and both requestedEnabled=0 and
activeInWorld=0. It draws the exact bounded GL11 frame via R91's
GL-state-restoring renderer and validates the **same native owner source
epoch again after painting**. The C++ mutex is not held across GL
drawing or Java array allocation. Any changed owner, context, surface,
framebuffer, source epoch or GL state prevents publication.

The **version-3 93-long wire** is:
\`[v=3,count,tab,fbW,fbH,8*R511-row,8*R512-switch,8-native-owner]\`.
The owner tail is \`[sourceTick,worldGeneration,worldReady,sprintKnown,
observedSprinting,requestedDisabled,activeDisabled,guiPresent]\`.
Java requires exact equality with native owner state immediately before
and after GL painting, validates all 85 integer geometry fields using
the existing R512 parser, and copies both immutable geometries and
actual source-state metadata into a source-bound render lease.
Neither this metadata nor the painted preview switch can create
a \`MenuNativeOwnerPaint\` request authorization. Every source callback
remains diagnostic-only with zero game writes.

The R511 45-integer and R512 85-integer JNI ABI methods remain
unchanged. The native switch rectangles **still advertise origin 1:
local preview only**; no native-owner-activated toggle is painted.
This accurately preserves the distinction between a *genuine native
owner observation* and a genuinely *interactive native switch*.

Explicit Java Attach option:
\`--original-gui-native-owner-gl11=6\`.
Agent option:
\`minecraft-original-guiscreen-native-owner-gl11-r514|ABSOLUTE_DLL\`.
Requires all R510-R513 consents plus
\`SLINKYWINKY_ORIGINAL_GUI_NATIVE_OWNER_GL11=1\`.
Synthetic Attach test bypass remains refused. A genuine original
Minecraft JVM is required for the opt-in live diagnostic.

Six new Java 8 source-shaped fixture tests exercise the R514 wire
and owner-joined original GUI screen: accepted state, forged enabled
selection, replayed native sequence, missing native drawing, changed
WGL context and source owner selection mismatch. These tests substitute
a fake source and native painter, so they **do not claim a live
original Minecraft GL11 run**. Native JNI source is compiled by the
Windows integration workflows, which still do not launch the original
Mojang client.

**Remaining reconstruction work:** authoritative module-owner
publications into the actual painted menu control model (not merely
the read-only owner observation), validated original physical input,
true module-owner request and ACK on the original game thread, robust
beyond-six-tick lifecycle and the large remaining set of unimplemented
native module effects. R514 makes no additional gameplay module
functional by itself.
