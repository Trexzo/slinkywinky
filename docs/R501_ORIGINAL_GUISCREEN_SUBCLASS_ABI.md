# R501 — original Mojang GuiScreen subclass ABI admission

Earlier R492/R493 Java 8 fixtures only established that synthetic
source-shaped `r493 extends axu` could dispatch the four
obfuscated callback candidates. That does NOT establish that the real
Minecraft 1.8.9 `axu.class` permits construction or overriding.

R501 gates the SHA-1-pinned original Mojang JAR's **actual**
`axu.class` with a bounds-checked ClassFile decoder. The source must:

- Name the exact original `axu` class and be a public, concrete,
  non-final class.
- Declare an executable, externally accessible zero-argument
  `<init>()V` constructor usable by a direct first-party subclass.
- Admit the four source-verified callback definitions:
  `a(IIF)V`, `a(III)V`, `b(III)V`, `a(CI)V`.
  Each must have bytecode, be public or protected, and must not be
  private/static/final/native/abstract.
- Report the exact ClassFile SHA-256, class modifiers and constructor
  modifiers as metadata only. The original JAR/class bytes are not
  committed, exported or modified.

Six additional synthetic negative/positive tests reject private
or missing default constructors, final/abstract classes, a final
input handler and wrong class ownership.

The original source CI must emit
`R501_ORIGINAL_189_GUISCREEN_SUBCLASS_ABI_PASS`.

This is a SOURCE ABI prerequisite, not proof the live original
classloader can define a new `axu` subclass, resolve the separate
Java agent bridge class, install the GUI on the owner thread,
receive actual input, render the native ClickGUI or activate any
original module. Those remain runtime-acceptance gates.
