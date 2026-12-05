# R468 — SHA-pinned original GuiScreen tri-state on native tick owner

This adds the missing original vanilla 1.8.9 GUI presence source to
the existing R466/R467 primitive-only tick → native module management
boundary. It does **not** make original input interception safe.

## Original source and admission

The independently audited original Minecraft 1.8.9
`ave.A()Lave;` singleton getter and public `ave.m:Laxu;` field
(R173) supply a read-only GUI screen bit. Only opt-in
`minecraft-source-readonly` and related original source modes
bind `OriginalGuiScreenProbe`; the existing original `ave.class`
fingerprint SHA and Java 8 source class-loader checks remain mandatory.

The first admitted Minecraft client-thread callback owns this new
probe instance; it is **not** the separate renderer-owned R173 instance.
The probe returns -1/refused, 0/no screen or 1/screen present. A
refused sample in an original source session fails closed. All other
modes, including the disposable named-class attachment fixture, must
send **-1 UNKNOWN**, never a fabricated menu-closed state.

## ABI and native owner

The prior `nativeObserveFrame` six-arg ABI, R467.1
`nativeObserveFrameWithSprint` eight-arg ABI, seven-long
`nativeReadOriginalSprintOwner` ABI, and five-long sprint source
status are unchanged.

New explicit `nativeObserveFrameWithGuiSource` (nine args) carries
the GUI tri-state in the **same zero-action JNI frame**. Native
preflight refuses anything outside -1/0/1 before incrementing the
ledger. `OriginalSprintDisabledOwnerBridge` checks the value and
sets its copied `SprintUpdateInput.gui_open`, but keeps all modules
**disabled**, preventing a policy proposal or gameplay write. The
new `nativeReadOriginalSprintOwnerWithGui` returns the existing
seven owner primitives plus GUI tri-state, and Java compares exact
tick, generation, world, Sprint and screen values.

C++ tests exercise GUI open/closed/unknown, source epoch transition,
and wrong enum poisoning. The Java8 disposable JNI test checks the
new symbols and legacy ABI simultaneously; the attach fixture must
report GUI UNKNOWN and `nativeClickDelivery=0`.

### Limitations

This read-only `ave.m` snapshot does not indicate who owns or has
consumed LWJGL events, focus, key-up or click transitions; R171/R174
audits identified many overlapping vanilla input consumers. R468
cannot authorize ClickGUI input delivery, module selection, event
suppression, or real Sprint actions. A live supervised original game
GUI open/close tick trace (including world join/leave) is still
needed. No real-game acceptance is inferred from fixture tests.
