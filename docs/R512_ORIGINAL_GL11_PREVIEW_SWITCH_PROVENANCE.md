# R512 — GL11-painted switch versus native-owner switch provenance

R511 establishes the exact original GuiScreen -> WGL -> native GL11
**painted row** receipt. A painted row is not necessarily a switch,
and even an actionable-looking switch may be a local GUI preview.

R512 adds a second **explicitly opted-in**, six-owner-tick diagnostic
that distinguishes the switch hit box from its parent row on the
*same rendered native frame*. It reuses the bounded GL11 renderer's
exact source card and switch geometry and verifies the center using
\`hit_test_menu\`.

A separate native one-pass JNI function returns **85 integers**:
\`[v=2,rowCount,tab,fbW,fbH,8*(catalog,L,T,R,B),
8*(switchL,switchT,switchR,switchB,origin)]\`.
The original R511 45-integer v1 ABI is preserved. Switch origin can
be ONLY 0 (not hit-testable) or 1 (local **preview only**). An alleged
origin 2 (native module owner) is rejected by both native emission
and the entire Java 8 receipt validation. No copied source flags,
Java GUI local preferences or native-looking pixels are allowed to
manufacture module-owner authority.

The Java owner-tick reuses R508 scaled-coordinate conversion, R509
WGL identity, R510 actual paint receipt and R511 one-shot source
candidate matching. Both press and release must be inside the
same verified painted preview-switch rectangle. It records only the
preview catalog index and matching/denial counters. It never writes
MenuState, sets a module requested flag, dispatches original
Minecraft input or produces a native owner ACK.

Mode: \`minecraft-original-guiscreen-switches-r512|DLL\`.
Java Attach option:
\`--original-gui-preview-switches=6\`, requiring all R510/R511
consents plus \`SLINKYWINKY_ORIGINAL_GUI_PREVIEW_SWITCHES=1\`.
No synthetic Attach-test shortcut and no multiplayer input.

Four new Java 8 original-name fixture tests use an injected fake
GL11 v2 painter and test preview hit, body-only click, absent switch,
foreign thread, forged authority origin, missing native painter and
changed WGL owner. The existing native C++ row-geometry acceptance
now checks that every preview switch rectangle agrees with the exact
native \`hit_test_menu\` Toggle result on the same frame and **never**
claims native-owner provenance.

Important: **R512 is not native module activation.** The original
R510-R512 paint modes create an isolated, preview-only \`MenuState\`
on each draw. The authoritative native module manager and its
source-sequence/world-generation publication are NOT bound to this
original 1.8.9 GuiScreen. That missing source/ACK connection, actual
foreground LWJGL input ownership and real-game graphics acceptance
must be solved separately before enabling original gameplay toggles.
