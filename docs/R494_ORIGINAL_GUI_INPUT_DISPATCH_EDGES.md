# R494 — read-only original GuiScreen invocation edge inventory

R490/R493 determined exact candidate original Minecraft 1.8.9
`axu` class signatures: `a(IIF)V`, `a(III)V`,
`b(III)V`, `a(CI)V`. This alone does not establish
which mouse function receives a physical press/release, nor that the
client sends hardware events to them during an authenticated screen.

The new offline-only Java 8 ASM5 inspector
`R494VanillaGuiInputEdgeAudit` scans the pinned **original** `axu`
methods for direct LWJGL Mouse button-state, Keyboard event,
virtual `axu.a(III)V`, `axu.b(III)V`, `axu.a(CI)V`
calls, and records the original `ave.s()V` method's direct
calls targeting `axu`. It emits compact method/descriptor
callsite lines without exporting any Minecraft bytes. The entry
point runs only after whole-JAR size/SHA-1 verification. The
existing official Mojang JAR CI now invokes the inspector and
requires its complete read-only receipt.

The disposable synthetic negative-control exercise verifies
detection of both mouse calls and keyboard dispatch, then
removes the second mouse and keyboard links to ensure these are
not invented; a swapped class identity is rejected.

**Evidence limits:** these are direct static invocation edges
only, not a complete virtual call graph, source reachability,
control-flow proof of press versus release, or demonstration of
physical input in a live Minecraft session. Zero direct edges
may simply indicate an inherited or indirect dispatcher.
The inspector never loads or alters Minecraft classes, injects
bytecode, hooks input, publishes UI commands or performs native
gameplay actions. The R492/R493 subclass remains fixture-only.
