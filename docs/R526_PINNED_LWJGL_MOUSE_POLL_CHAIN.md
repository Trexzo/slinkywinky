# R526 — pinned Mojang 1.8.9 LWJGL2 mouse polling source chain

## Scope

Read-only verification of the **original** Minecraft 1.8.9 polling path,
using the Mojang client JAR validated by size 8,461,484 bytes and SHA-1
`3870888a6c3d349d3771a3e9d16c9bf5e076b908`.

The new ASM5 auditor inspects only the pinned original `ave.class`
and `axu.class`. It checks the static instruction path:

```text
ave.s()V
   -> LWJGL2 Mouse.next()Z  [direct Boolean loop fork]
      -> axu.k()V           [normal true branch]
         -> Mouse.getEventButton()I
         -> Mouse.getEventButtonState()Z
         -> Mouse.getEventX()I / Mouse.getEventY()I
         -> axu.a(III)V [press] / axu.b(III)V [release]
```

The `R526OriginalMousePollingChainAudit` explicitly verifies the
direct `Mouse.next` fork and normal-path reachability of `axu.k`
from the true branch, while refusing a handler reachable from the
false branch. It also checks each original handler event getter and
reuses R496's `ave.s -> axu.k/l` source ingress and R500's
`getEventButtonState` press/release branch semantics.

The Java8 synthetic negative controls reject missing polling,
missing/indirect callback, inverted branch, missing Boolean fork,
missing event button, missing event X/Y, missing button state,
detached GUI handler and swapped original class identities.

CI integrates the new audit into
`.github/workflows/original-189-audit.yml` and the ephemeral
`tests/official_189_render_audit.py` original-client verification.
Original Mojang binaries are never committed, copied to output or
loaded as running Minecraft classes.

## What this does not prove

This establishes *static normal-bytecode source provenance*, not
actual event delivery at runtime, physical mouse ownership,
the provenance of OS/LWJGL events, complete exception/reflection or
polymorphic dispatch, isolation from synthetic injected events,
native module authority, mutation, a real Sprint activation or
independent post-apply ACK. It also does not grant live control
permission; R525 and R523's disabled read-only gates are unchanged.

Next milestone: compare the running original method identities and
event-loop lifetime with original loaded-class verification, without
claiming or enabling physical input ownership from a static classfile
audit. Draft PR #5 remains unmerged; the 66 modules are not complete.
