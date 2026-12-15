# R468.1 — continuous stop request is one-shot

The R468 exact-head CI suite built the native and Java 8 artifacts
successfully and passed 215 of 216 CTests (with one experimental JVMTI
capability test correctly skipped). `native_agent_attach` failed its
post-cleanup second-stop negative control because the Win32
`--stop-observation` sender used `SetEvent` success as an acknowledgment.
A manual-reset event returns success from SetEvent even when the owner
has *already* received the same request; a slow or scheduled native
client cleanup can keep the event handle alive beyond a fixed sleep.

**Fix:** sender opens only an owner-created live stop event, claims a
PID-scoped sender mutex, and tests `WaitForSingleObject(event,0)` while
holding the mutex. It signals only if the event was unsignaled. Both an
already-signaled event and an ambiguous/busy/abandoned sender mutex
fail closed. No sender creates an event, resets it or attaches to
the JVM. Once signaled, the event remains signaled until native
owner-thread cleanup closes its last handle. A failed duplicate never
consumes the pending stop and cannot interrupt bytecode restoration.

A new Java 8 cross-process attachment smoke negative test sends a
*second* stop immediately after the first successful request, before
any cleanup sleep, then retains the existing later post-cleanup
refusal and `CONTINUOUS_STOP_ON_CLIENT_THREAD_PASS` + three exact
bytecode restoration receipt checks.

Scope: stop-request control semantics only. This does not enable
original-game input, gameplay actions, or module activation.
