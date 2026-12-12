# R531 — real Java 8 VM, generated original-shaped mouse polling chain

R530 achieved 15/15 exact-commit CI, including two successful
passive class retransformation sessions against a real disposable
Java 8 JVM. R531 makes that integration more representative of the
**original bytecode invocation chain**, without attaching to or
modifying Minecraft.

## Real JVM exercise

`r531_java8_actual_vm_original_shape_chain` launches Java 8 with
the **test-only** R530 `-javaagent`. It requires the exact test-agent
option, the pre-existing R530 disposable environment gate, an
additional R531 gate, and the expected main class.

Using ASM, the fixture emits only local test-generated types named:

- `ave` with `s()V` invoking `org.lwjgl.input.Mouse.next()Z`
  and conditionally invoking `axu.k()V`
- `axu` with `k()V` retrieving event button, state, X, Y and
  invoking either `a(III)V` or `b(III)V`
- A local synthetic `org.lwjgl.input.Mouse` class supplying
  deterministic queued button-state events

These classes are defined under one **isolated test classloader**,
with a shared synthetic CodeSource. The fake JAR-shaped CodeSource
URL identifies the test fixture only; the test does not use or
require any actual original game JAR.

The production `OriginalMouseAdmissionSessionFence.begin` checks
unique loaded class identities and loader/source ownership. The
production `OriginalMousePassiveCapture.capture` performs actual
JVM retransformation, returns `null` for both transformations,
and positively removes the passive observer. The production
`OriginalMouseLoadedPollingPreflight.validatePair` then checks
both original-shaped bytecode paths against the **synthetic fixture
fingerprints**, including the normalized executed classfile shape.
Finally the session fence checks class identity again.

## Behavioral evidence and negatives

The test invokes the generated `ave.s()V` bytecode in the real JVM
for three deterministic **synthetic events**:

1. Mouse.next=true and state=down → axu.a(III)V increments press
2. Mouse.next=false → no GUI callback
3. Mouse.next=true and state=up → axu.b(III)V increments release

It then presents two altered classfile byte arrays for the
running `ave` and `axu` execution shapes. They must be refused
against pristine source fingerprints, without modifying either
loaded JVM class.

## What R531 does not claim

R531 does **not** substitute synthetic fingerprints for the pinned
original Mojang `AVE_HASH`/`AXU_HASH` in the production live
preflight. It cannot certify physical input provenance, OS mouse
ownership, a live original Minecraft loader, native apply/ACK,
Sprint enablement, or gameplay parity across all 66 modules.

The independent R526 real Mojang 1.8.9 JAR static audit remains
required. Live original-class admission remains an **explicit
operator-controlled** future test, not a result of these fixtures.
Draft PR #5 remains unmerged; no gameplay module requests are
enabled.
