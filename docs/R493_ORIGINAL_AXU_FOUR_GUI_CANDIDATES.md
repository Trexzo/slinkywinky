# R493 — exact original GuiScreen four callback-candidate shape

The independent Mojang SHA-1-pinned 1.8.9 CI audit for R490 printed:

`R490_ORIGINAL_AXU_GUI_INPUT_SIGNATURES_STATIC_PASS draw=a mouse=a,b keyboard=a`

Those are **original obfuscated method names grouped by descriptors**:
`a(IIF)V` (draw), `a(III)V` and `b(III)V` (two mouse
candidates), and `a(CI)V` (keyboard candidate).

R493 upgrades the source audit to require exactly this method-name
and descriptor candidate set on the independently verified official
JAR and emits a separate
`R493_ORIGINAL_AXU_FOUR_CALLBACK_CANDIDATES_STATIC_PASS`.
Three synthetic negative controls reject a missing or surplus mouse
candidate and confirm the exact set. No source JAR/class is written
to the repository or artifacts.

The dormant ASM Java 8 fixture now emits `r493 extends axu`
overriding **all four** original-source-shaped candidate signatures.
Each override delegates first to the corresponding original-name
superclass method before a bounded, thread- and screen-bound receipt.
A new `r493_java8_original_gui_four_callback_shape` test proves
each method's dispatch, superclass invocation, refusal on foreign
thread, and refusal after a different vanilla GuiScreen becomes active.

**Important:** a method descriptor/name audit does not establish
whether `a(III)V` is a press and `b(III)V` a release, nor which
exact original vanilla caller invokes them on physical events.
Those semantics still need original bytecode callsite tracing and
a real-client session. The fixture accepts neither arbitrary
production class names nor runtime class injection; the standalone
agent remains disconnected from this code, and no native gameplay
module is armed.
