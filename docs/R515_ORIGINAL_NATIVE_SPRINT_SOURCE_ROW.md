# R515 — original native-disabled Sprint state painted on its actual Move-tab row

## Change

R514 verified genuine source Minecraft 1.8.9 native C++ Sprint owner
observations before and after each GL11 draw. But the rendered menu
still defaulted to Combat, where Sprint (catalog index 25) does not
appear. A correct native owner receipt does not prove that the *actual
Sprint GUI control* was rendered using that state.

R515 introduces an isolated, read-only original-game diagnostic.
The actual original \`ave.s()V\` owner tick observes the in-world
player, actual Sprint bit, and JNI-owned C++ R467 disabled Sprint
module source. The GL11 owner draws the bounded Move tab at standard
scroll offset 2, placing Sprint in the visible 8-item page.
The renderer uses a new dedicated
\`MenuNativeReadOnlySprintPaint\` which carries the **actual source
sequence and generation**. It is intentionally **not**
\`MenuNativeOwnerPaint\`: the latter is a different,
permission-bearing GUI module request/ACK surface. R515 never sets it.

A distinct native GL11 method
\`WglMenuOverlayHost::draw_bounded_readonly_sprint_rows\` verifies
the source, the exact Sprint module/catalog identity (25), viewport
and complete-row clipping **before issuing GL draw commands**.
The GL renderer takes only the zero-valued source-selected and
source-active native bits for the Sprint row; it does not read or
change UI preview toggles or original Minecraft player sprinting.
All other rows remain inert previews. The original source window
may have different physical dimensions; a clipped Sprint row is
refused, not guessed.

The new JNI entry
\`RendererWglEvidence.nativeDrawBoundedSprintOwnerRow\`
opens the same R91 original WGL bounded source renderer and compares
the *same existing native ObservationRuntime* source/owner snapshot
before and after GL painting, retaining GL restoration guarantees.
The 96-long **version-4** wire is:

\`[v4, rowCount, MoveTab=1, fbW, fbH, 8*(catalog,L,T,R,B),
8*(switchL,switchT,switchR,switchB,previewOrigin),
8*(sourceTick,generation,worldReady,sprintKnown,sprinting,requestedDisabled,activeDisabled,GUI=present),
ownerCatalog=25,sourceTick,generation]\`.

The Java R515 original GUI frame lease validates the entire R514
version-3 receipt, exact real native owner source, Move tab,
and exactly **one actually painted Sprint switch** at catalog 25.
It checks that the distinct read-only source record has the same
source tick and world epoch, that native-selected/active are still
both zero and that switch origin remains **preview (1)**.
Changed framebuffer/WGL owner, new GUI, foreign thread, stale
native source, forged module selection or clipped/absent Sprint row
fail closed. The source copy returned by
\`paintedSprintSourceSnapshot\` is read-only diagnostic data,
not permission for input, a native module request or an ACK.

All legacy native preview entry points, R511 45-int,
R512 85-int, R514 93-long, and original game-input APIs are
unchanged. No gameplay action, input interceptor, module policy or
native module-state mutation is enabled.

## Opt-in mode

Java Attach:
\`--original-gui-sprint-source-gl11=6\`.

Agent:
\`minecraft-original-guiscreen-sprint-source-gl11-r515|ABSOLUTE_DLL\`.

Requires all R510-R514 environment consents and additionally
\`SLINKYWINKY_ORIGINAL_GUI_SPRINT_SOURCE_GL11=1\`.
The original-only test bypass remains refused. Only a pinned
real original Minecraft 1.8.9 runtime can run production diagnostic.

## Verification and gaps

The R515 C++ geometry test checks source row placement at 720p,
1080p, small-window clipping refusal and forged index, generation,
active/selected state and mixed native-paint rejection.

Six Java 8 source-shaped fixtures check accepted genuine source,
forged enabled selection, replayed epoch, wrong catalog index,
changed WGL context and source owner selection mutation. These
fixtures inject an isolated fake original world and fake JNI result,
**not an actual running Minecraft game**.

The serious remaining gate is to authenticate the native module
request/ACK as an action from genuine original GLFW/LWJGL input
rather than the read-only preview geometry, ensure exact source
ownership over transitions/restarts, then implement the many
gameplay modules missing real original-client integration.
R515 adds no working gameplay module and PR #5 stays draft.
