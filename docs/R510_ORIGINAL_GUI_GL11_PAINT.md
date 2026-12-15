# R510 — source-authenticated first-party GUI invokes existing bounded native GL11 menu

## Implementation

R510 introduces a **separate, operator-opted-in six-tick original-client mode**:
\`minecraft-original-guiscreen-gl11-r510|ABSOLUTE_CANONICAL_slinkywinky_jni.dll\`.
The Java 8 Attach CLI exposes this as
\`attach PID ABSOLUTE_slinkywinky_agent.dll --original-gui-gl11=6\`.
The caller must independently set these environment variables to \`1\`
in the invoking process:

- \`SLINKYWINKY_ORIGINAL_GUI_GL11\`
- \`SLINKYWINKY_RENDER_CALLBACK\`
- \`SLINKYWINKY_RENDER_CONTEXT\`
- \`SLINKYWINKY_RENDER_OVERLAY\`

The CLI rejects the synthetic Attach-test bypass, verifies the same
Minecraft candidate process and requires both adjacent instrument-agent
and native JNI libraries. The agent still gates the original loaded
Mojang 1.8.9 \`ave\`/\`axu\` SHA and subclass ABI, installs only the
finite original game-tick hook, restores original bytes and closes
the first-party GuiScreen on the original game owner.

R510 reuses the already-tested R91 native
\`RendererWglEvidence.nativeDrawReadOnlyOverlay\` function, backed by
\`drawValidatedMenuOverlay(...,MenuGL11Mode::BoundedOverlay)\`. It
validates **current** WGL HGLRC/HDC and exact GL viewport, draws one
bounded preview-menu frame with the existing GL11 renderer, then
rechecks viewport, matrix mode, GL stack depths, current color,
context and DC before returning a true **paint receipt**.

The injected first-party \`r503 extends axu\` continues to run the
original vanilla \`super.a(IIF)V\` first. The existing R509 source
callback gets a native WGL snapshot; only if the caller is still
the exact same GUI/world/player/thread and same viewport does R510
invoke the original, existing GL11 drawing JNI entry. Source frame
sequence and the successful native paint receipt are held in a finite
owner-bound \`ThreadLocal\` lease. Any false native result, missing or
changed WGL context/viewport or invalid source geometry poisons the
lease; no stale draw will be reused.

A mouse candidate remains a **diagnostic**, never a game action.
R510 can mark it \`gl11Matched\` only if both mouse edges came
after the exact currently painted native GL11 source frame, with
unchanged GUI scale and coordinates. R509 passive matching remains
unchanged; R504 stays entirely JNI-free. Neither mode performs a
menu row hit-test, forwards a native command or invokes a gameplay
module. The rendering overlay itself is a native **preview** using
fresh local MenuState, not a reconstruction of fully live game state.

## Validation

Three Java 8 generated-original-class fixtures cover a successful
super-first owner-draw-to-native-painter call, foreign-thread refusal,
painted-frame mouse pairing, press/release split across two frames,
a false painter result, source WGL context change, and safe
successor-screen ownership restoration. These fixtures substitute a
fake native paint receipt: they do not prove any real GL display or
original game actually ran. The existing R91/R453 Windows WGL
workflows independently test the real C++ native renderer.

All existing R502–R509 tests remain selected by the dedicated
workflow. Original-client runtime acceptance still requires the
actual Java Attach option on a real, SHA-pinned Minecraft 1.8.9
process with a visible and verified WGL context.

**Still unimplemented:** first-party native row hit-testing and
module-origin frame receipts, source-aware keyboard/mouse handling
beyond read-only observation, native module-owner request and ACK,
long-lived original-client GUI lifecycle, and most reconstructed
gameplay integrations. PR #5 remains draft.
