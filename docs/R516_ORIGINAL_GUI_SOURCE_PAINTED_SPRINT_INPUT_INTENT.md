# R516 — original GuiScreen click candidate into native one-shot Sprint input INTENT

R515 paints the genuine original native-disabled Sprint state on
catalog index 25 of the original GUI Move tab. However, the mouse
candidate at this preview switch was classified only in Java, and a
Java-supplied GUI hit was not independently verified against the
exact switch rectangle the native GL11 backend actually drew.

R516 adds an owner-lifetime, one-shot **read-only input intent**
boundary. This is **not** a native module-control request or an
acknowledgement; the original game's Sprint module still has
\`requested_enabled=false\` and \`active_in_world=false\` throughout.

The existing \`ObservationRuntime\` now contains a separate
\`OriginalSprintPaintedInputLease\` value-only model, created with
the actual original game-owner thread. Its \`publish\` method is
invoked only through R516's separately opted-in GL11-painting JNI
entry \`nativeDrawSprintIntentFrame\`. The WGL/GL state restoration
and exact original source Sprint owner are checked before and after
the very same GL11 draw. **Only the actual C++-calculated** Sprint
switch rectangle, exact source epoch, draw frame sequence and
framebuffer dimensions are deposited into that opaque native
observation context. Java cannot publish arbitrary geometry to
this native lease.

At the next original \`ave.s()V\` game tick the existing R498–R512
callback chain consumes one original GuiScreen left-button
press/release candidate on that same source screen. The exact
R515 painter checks the original GUI screen, owner thread,
frame sequence, framebuffer mapping, actual Sprint catalog index,
and R512's one-shot preview-switch geometry. The true native
owner is independently observed again, with generation unchanged,
source tick exactly one after the painted tick, world ready,
GUI present and native Sprint selected/active both still zero.

Only after these tests does Java call
\`RendererWglEvidence.nativeConsumeSprintIntent\`. On the native
owner thread that entry checks the same C++ observed owner, then
consumes the original GL11-painted switch lease with the
source-provided physical pixel coordinates. It refuses off-switch
press or release, wrong mouse button, different frame, stale or
replayed click ID, foreign owner thread, another world generation,
or a time jump beyond exactly one source tick. Any failed native
consume retires the earlier painted lease; it cannot be retried
with different coordinates. A successful consumed lease cannot
be consumed twice.

The exact nine-long *intent-only* wire is:

\`[version=1,candidateId,paintedTick,observedTick,worldGeneration,
originalDrawFrameSequence,catalogIndex=25,request=0,ack=0]\`.

Java compares each field against the actual game-owner source
and previously painted native owner state. It records an accepted
diagnostic intent but does not mutate any Java or C++ module
request queue. The original source mouse callbacks still invoke
vanilla super first; there is no interception or suppression.
No Minecraft player movement, Sprint keybind, packet, render
profile or gameplay engine is altered by this change.

R516 has a separate original-only and finite (six game-tick)
opt-in mode, without weakening the earlier entry points:

- Attach: \`--original-gui-sprint-intent-readonly=6\`
- Agent: \`minecraft-original-guiscreen-sprint-intent-r516|ABSOLUTE_DLL\`
- Additional explicit consent:
  \`SLINKYWINKY_ORIGINAL_GUI_SPRINT_INTENT_READONLY=1\`

All R510–R515 consents remain required. Synthetic Attach-test
mode is forbidden, as in previous original-client gates.

Verification:

- New C++ \`r516_native_original_sprint_painted_input_intent\`:
  exact next-tick source admission, candidate one-shot,
  stale frame, off-switch edges, wrong button/world, foreign
  thread and forged catalog/origin.
- Seven new Java 8 source-shaped variants:
  valid one-shot original candidate, forged request bit,
  replayed painted tick, forged world generation, non-Sprint
  click, native-owner selection forgery and context replacement.
- All existing original GUI and native JNI checks remain enabled.

The Java fixtures use fake native/JVM input and are not a live
Minecraft runtime acceptance. R516 has **no module activation
or native owner ACK**, and cannot be considered 100% original
Slinky reconstruction. PR #5 remains draft.
