# R490 — authoritative vanilla GuiScreen input-signature inventory

The Forge 1.8.9 R212 experiment demonstrates Minecraft-owned
`GuiScreen` dispatch in a disposable environment. That source code
uses deobfuscated method identifiers. Porting the screen to the
standalone original client must NOT assume those method identifiers
are preserved in the official obfuscated `axu.class`.

R490 extends the already SHA-1-pinned official Minecraft 1.8.9 JAR
read-only source audit. After the R485 `ave.a(Laxu;)V` and active
screen field admission, the auditor inspects the actual original
`axu` ClassFile's method metadata, and inventories nonstatic,
executable candidates with these Java method descriptors:

- `(IIF)V` — GUI draw-family signature candidate
- `(III)V` — mouse-button-family signature candidate
- `(CI)V` — typed-key-family signature candidate

Only public/protected, nonfinal, nonstatic, executable candidates
are included; private and package-private-only methods are not
treated as portable subclass overrides. Ten synthetic ClassFile
tests now cover these access and lifecycle-related shape negatives.

The exact obfuscated method **names** are printed from the original
official JAR only, alongside
`R490_ORIGINAL_AXU_GUI_INPUT_SIGNATURES_STATIC_PASS`.
No JAR or original class bytes are exported, modified, committed or
included in an artifact. Ten synthetic ClassFile tests cover positive inventory, missing
descriptors, wrong owner, method order, and inaccessible or
non-overridable candidates.

This is signature-level evidence only, not a proof that a particular
callback is the one invoked by original physical input. The original
bytecode callsites, override visibility, GUI draw initialization,
focus semantics, and first-party screen subclass load path must be
verified separately before any live interception, native menu input
delivery or gameplay activation. R486–R489 remain dormant.
