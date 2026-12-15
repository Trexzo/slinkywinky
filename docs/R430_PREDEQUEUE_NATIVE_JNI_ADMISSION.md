# R430.1 — GUI native requests checked before real JNI dispatch

The R427 acknowledgement fence prevented accepting a reply in a different
world generation, but the prior R405/R419 JNI adapters could still dequeue
a stale pending request before that check and pass it to the Java owner.

R430 introduces `GuiModuleControlHandoff::take_on_module_owner_if_current(feed)`.
The check requires that the exact source sequence, world generation and
pre-toggle module bit still match the immutable owner publication. A stale
request retires **only its own handoff**, preserving an independently advanced
healthy module feed for a new input session. The older zero-argument dequeue
remains for legacy offline consumers, not for new effect-capable integrations.

R430.1 migrates the two real first-party JNI callsites in
`src/r405_four_native_gl11_jni.cpp`:

- R405 title-screen four-module source-owned GL11 mouse-up path
- R419/R420 in-world Anti Debuff source-owned GL11 mouse-up path

No separate mouse event, Java input, native module capability, packet action,
or loader behavior is introduced. The existing JNI owner acknowledgement,
world-generation guard and shutdown semantics remain in place.

## Reproducible verification

The updated `r210_gui_module_request_ack_owner_lifecycle` CTest fixture
now invokes the checked owner dequeue and asserts:

- a pending request becomes invalid after a world-generation change
  *before* an effect can be applied
- an intervening same-world source publication invalidates the old request
- the healthy newer source feed remains available after either rejection
- a matching fresh request can still be dispatched and acknowledged

The existing Windows JNI preview and native GUI integration workflows build
and test the migrated R405/R419 callsites. Check the exact branch-head CI
results rather than treating a committed source change as a live pass.

## Boundaries

This only checks the published source at dequeue. An independently admitted
Minecraft game owner must still verify its game-thread/world state immediately
when applying any real game action. No original proprietary event hook is
claimed verified, and the original standalone Slinky runtime remains
incomplete.

## Post-dequeue acknowledgement/version race

The original dequeue-time R430 fence protects against state changes before
dispatch. A second race remained *after* dequeue: acknowledgement could
publish an old response (or quarantine an unrelated feed) after the producer
advanced its source sequence or world generation.

The existing module feed now owns a conditional version-checked publish
transaction. The handoff can acknowledge only if its original source
sequence and generation remain current at commit time. A stale
acknowledgement retires its **handoff** and leaves newer authoritative
source state untouched. Denial also preserves the feed. A malformed
independent producer publication still quarantines as before.

These are independently specified, offline owner-model transactions; a
successful ACK alone does not grant game activation.
