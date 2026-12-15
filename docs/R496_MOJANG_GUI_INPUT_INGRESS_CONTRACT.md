# R496 — exact Mojang GUI input ingress source chain

The successful R494 official Mojang 1.8.9 audit demonstrated all
of the following **direct static** invocation facts in the SHA-1
pinned original game JAR:

- `ave.s()V` invokes both `axu.k()V` and `axu.l()V` with
  `INVOKEVIRTUAL`.
- `axu.k()V` contains exactly one LWJGL Mouse
  `getEventButtonState()Z` read and one virtual call each to
  `axu.a(III)V` and `axu.b(III)V`.
- `axu.l()V` contains two LWJGL Keyboard event-read calls and
  one virtual `axu.a(CI)V` call.
- There are eight direct `ave.s()` -> `axu` invocation sites,
  including the two candidate input handlers.

R496 changes the previously descriptive ASM-only R494 report into a
strict, fail-closed `exactCandidateIngress` regression, plus the
eight-callsite boundary on the verified official original. This
prevents an apparently compatible replacement JAR or a changed
source shape from passing without the complete tick -> GUI handler
-> virtual callback chain. It is invoked by the real Mojang
source workflow and must emit
`R496_ORIGINAL_MOJANG_189_GUI_INPUT_INGRESS_PASS`.

The synthetic ClassFile regression now includes positive
`ave.s -> axu.k/l` dispatch and independent negatives for
missing mouse callback, missing keyboard callback, mouse callback
orphaned from tick, keyboard callback orphaned from tick, and a
swapped original class identity.

**What is NOT proved:** This is a static direct-method-call path,
not a verified physical mouse event, a complete transitive call graph,
a branch proof that `a(III)V` means press and `b(III)V` means
release, loaded-class uniqueness, or native module ownership.
Original runtime input capture, graphical rendering, JNI action
acknowledgements and live unloading remain gated. No original
classfile is changed, exported or bundled in the project.
