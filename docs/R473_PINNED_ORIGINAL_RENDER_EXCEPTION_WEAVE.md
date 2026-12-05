# R473 — exact Mojang renderer exception-safe bytecode proposal

R470–R472 prove reversible No Hurt Cam field actions and exception
cleanup in **disposable original-name fixtures**. R473 adds the first
memory-only exception-safe ASM transformation for the *actual* SHA-1
verified vanilla Minecraft 1.8.9 renderer class `bfk`.

`OriginalNoHurtCam189RendererWeaver.weavePinnedOriginal(byte[])`
requires the known original `bfk.class` SHA-256
`8a4ce93bbf272398ea298d2ed363f75211dd469fcd3b66682a387e4738a419a2`.
It transforms precisely one public concrete `bfk.a(FJ)V` method:

- A protected `OriginalNoHurtCam189RenderHooks.onEnter()` before
  Mojang's original body.
- An `onExit()` before each original normal RETURN.
- One trailing catch-all: pass the *same* Throwable through
  `onThrowable(Throwable)` and rethrow it unchanged.
- The original code instructions, method declarations and existing
  exception-handler priority are preserved. The writer calculates only
  stack sizes; it does not resolve game classes to synthesize frames.
- The new handler uses the exact declared JVM locals
  `bfk,float,long`; the original renderer and game JAR never leave
  transient CI memory, and transformed class bytes are never stored.

The dormant hook bridge can own an externally source-authorized
`OriginalNoHurtCam189RenderTransaction`, but currently has **no
production caller to admit it**. This deliberately prevents an
unverified GUI control or read-only Mojang renderer observation from
granting gameplay writes.

`OriginalRendererFrameDiagnosticAudit.checkExceptionSafe()`
independently tests the exact source transformation in CI. It checks
that the sole changes to the complete target operation trace are
`onEnter`, `onExit` at each return, and
`DUP/onThrowable/ATHROW`; the exception-handler count increases
by exactly one, the unchanged original input byte array is verified,
and a one-byte-corrupted renderer is rejected. The Mojang JAR read-only
workflow requires the unique marker
`R473_PINNED_ORIGINAL_RENDER_EXCEPTION_WEAVE_MEMORY_ONLY_PASS`.

Still required before a playable standalone module: a live
Instrumention source admission on the game thread, exact rendered
callback verification, native ClickGUI/module-owner acknowledgement
(rather than preview-only controls), correct STOP/world-change
cleanup and actual in-world rendering-effect acceptance. The new
weaver is not yet attached to live Minecraft and proves no current
commercial Slinky gameplay parity. PR #5 remains draft.
