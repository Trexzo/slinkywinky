# R513 — original game-tick observation into the existing disabled native Sprint owner

Separately opted-in six-tick original Minecraft 1.8.9 GuiScreen
diagnostic: on the exact bytecode-admitted \`ave.s()V\` client tick,
\`ObservedState.sample()\` reads the real world/player/Sprint source.
The already existing R467/R468 JNI \`nativeOpenObservation\`,
\`nativeObserveFrameWithGuiSource\`,
\`nativeReadOriginalSprintOwnerWithGui\` and
\`nativeCloseObservation\` methods are reused, preserving their
public ABI. They open a real C++ \`ObservationRuntime\`, validate a
zero-action source observation, and read the actual
\`OriginalSprintDisabledOwnerBridge\`/\`SprintObservationPreview\`
owner state, with module selection **disabled**.

R513 requires exact monotonically increasing tick/source generation,
source GUI present, world/player present, observed Sprint bits
matching the native owner, and requested/active both zero.
Invalid native owner data, wrong game thread, world replacement,
or failed owner-thread close refuses the session. No Java object,
game pointer or UI preview state is sent to the native manager.
JNI context cleanup and reflection release occur on the game owner.

Java Attach option:
\`--original-gui-native-owner-readonly=6\`.
Agent option:
\`minecraft-original-guiscreen-native-owner-readonly-r513|ABSOLUTE_DLL\`.
Requires all existing R510-R512 environment consents and additionally
\`SLINKYWINKY_ORIGINAL_GUI_NATIVE_OWNER_READONLY=1\`.
No synthetic Attach-test shortcut.

Six Java 8 fixture variants cover valid source snapshots,
forged enabled selection, replayed native sequence, changed GUI
presence, foreign-thread admission, and failed native cleanup.
These use a fake JNI backend and are not a live Minecraft acceptance.

This is the **first production original GuiScreen mode that consumes
the existing real native Sprint owner** rather than preview state.
It does NOT join that owner to the GL11 painted switch, enable Sprint,
deliver real LWJGL input, or implement the other native modules.
Actual original-client runtime testing remains required. PR #5 is draft.
