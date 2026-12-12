# R497 — source-only Boolean mouse-event branch control-flow probe

The successful R494/R496 official Mojang Minecraft 1.8.9 audits
proved that `ave.s()V` invokes `axu.k()V` and that the latter
calls `Mouse.getEventButtonState()Z` and both obfuscated candidates
`axu.a(III)V` / `axu.b(III)V`. Neither fact alone identifies
whether a candidate receives press or release.

R497 introduces a **read-only** ASM5 conditional-control-flow
inspector for the exact `axu.k()V` source. The inspector
reconstructs normal Java bytecode fallthrough, conditional and
unconditional branches, and switch targets. It specifically checks
whether the invocation result of `getEventButtonState()Z` is
consumed immediately by `IFEQ` or `IFNE`, and computes the
reachable `a(III)V` / `b(III)V` callbacks from both Boolean
successors. It does **not** substitute a branch or alter original
bytecode.

A synthetic Java 8 bytecode fixture proves that the inspector:
(a) distinguishes `true -> a` / `false -> b`,
(b) catches an inverted mapping, and
(c) refuses to infer callback state when no direct Boolean
conditional exists. The existing official source workflow now
executes the inspector against the original SHA-1-pinned JAR
and prints a bounded single-line normal-path diagnostic:

`R497_OFFICIAL_MOJANG_189_MOUSE_FORK_OBSERVED`

**Admission policy:** the read-only original result is diagnostic
until its exact-jar branch result is reviewed. A method can have
exceptional, asynchronous, indirect, or additional input paths
not represented by these ordinary CFG edges. This probe cannot
prove physical input ownership, safe modal focus, or original
client gameplay parity. The original JAR is neither committed
nor exported, and live input hooks remain disabled.
