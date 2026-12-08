# R527 — loaded original Minecraft mouse-polling class preflight

R526 established the exact Mojang Minecraft 1.8.9 static input chain
`ave.s()V -> Mouse.next()Z -> axu.k()V -> a/b(III)V`, based on
the SHA-1-pinned original Mojang client. R527 verifies that the **classes
currently loaded in the original Java 8 game JVM** are identical in
execution shape to those pinned source classfiles.

## New explicit Attach mode

```text
minecraft-original-mouse-polling-loaded-r527
```

This optional mode is not invoked by normal gameplay, GUI trial or
module startup, and is never enabled automatically.

The preflight:

1. Reuses R502's SHA-pinned `ave`+`bfk`+`axu` loaded-class
   admission, code source, bytecode, original classloader and
   first-party callback visibility rules.
2. Resolves exact already-loaded `ave` and `axu` class identities
   from the same owner classloader and fails on duplicate or foreign
   originals.
3. Reads classfile resources from that loader and checks hardcoded
   original SHA-256 values for both classes.
4. Inspects the source `ave.s()V` method for exactly one direct
   LWJGL `Mouse.next()Z` and exactly one `axu.k()V` call, plus the
   original `axu.k()V` event button/state/X/Y and A/B callbacks.
   Branch control flow and press/release semantics are independently
   verified by the existing R526 pinned-original source audit.
5. Uses one temporary **passive** `ClassFileTransformer` to capture
   the VM-executing `ave` and `axu` classfile shapes on one
   retransformation. The transformer returns `null` for every class.
6. Confirms one capture each, independently confirms observer removal
   and compares execution bytecode to pinned source using R90's
   normalized bytecode-shape equivalence (not just JAR resource SHA).
   If registration or removal is uncertain, it retains the global
   instrumentation lock and refuses re-attach.

## Test coverage

`r527_java8_original_mouse_loaded_polling` tests synthetic Java 8
classfile pairs. It accepts a matching original-shaped source/loaded
pair and refuses **13** independent negative cases: source hash
mismatch; missing event poll, GUI callsite and wrong class identity;
missing button, state, X, Y, press or release methods; changed
runtime execution of either class with pristine source resource;
and a mismatched pinned GUI source hash.

These are isolated **source-shaped ASM fixtures**, not a running
Minecraft process. R526's separate original-JAR audit remains active
and continues to verify actual Mojang source bytecode. The new
R527 test is included in the Java 8 GUI CI suite.

## Safety and verification limits

R527 adds no handler weave, mouse-event poll, key interception, native
module call, in-world action, Sprint enable, packet write or ACK. It
provides no physical hardware or OS-level input ownership guarantee.
The live opt-in preflight cannot be claimed PASS until run against
an actual user's original Minecraft 1.8.9 JVM. Build and synthetic
test CI success establishes the code/test contract only.

Draft PR #5 remains unmerged; the broader 66-module reconstruction
is not yet complete.
