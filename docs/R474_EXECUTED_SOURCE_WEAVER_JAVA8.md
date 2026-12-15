# R474 — executable JVM verification of the pinned renderer weaver

R473 audits a bytecode-only exception-safe transform of the actual
SHA-256-pinned Mojang Minecraft 1.8.9 `bfk.a(FJ)V` method. An offline
trace is not the same as a JVM verifier or a runnable renderer.

R474 makes the first disposable Java 8 fixture execute the exact
`OriginalNoHurtCam189RendererWeaver.weaveAdmittedBytes` transform
used by the pinned-source public API. The fixture generates a small
`bfk.a(FJ)V` body, weaves the original entry/return/ATHROW callbacks,
loads the resulting class in an isolated loader, and invokes it only
through original-name `ave.av()`.

A separate `OriginalNoHurtCam189RenderHooks` lease connects the
actual woven callbacks to the R469 real-field Port and the R470
first-party `NoHurtCamFieldActions` transaction. The new executable
test verifies:

- Forged SHA, absent source admission, absent action permission, absent
  native selection, and overlapping lease attempts cannot activate it
- When no lease exists, the woven renderer runs without any game-field
  writes
- An explicitly admitted three-frame lease performs the exact old
  `pr.av:int` sentinel action, balances all three pre/post receipts,
  restores the saved int and prevents any further write
- A true JVM exception from inside the untouched renderer body is
  rethrown, and the original field is restored via the injected catch
- If the active world changes immediately before that exception,
  restoration still targets the old player, never the new player

CTest: `r474_java8_original_renderer_exception_weave_action`

This test uses generated classes, never real Mojang runtime data or
the commercial Slinky binary. The actual Mojang source transform is
independently audited in R473; R474 covers JVM execution of the same
weaver, not in-game parity. The standalone injector STILL DOES NOT
install the new hook or call `OriginalNoHurtCam189RenderHooks.admit`.
The admission boolean is merely a fixture-controlled gate pending
real native owner, GUI and lifecycle integration. Do not mark the
module active or advertise original client parity yet.
