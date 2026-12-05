# R468.2 — unblocked Java 8 Attach integration logging

## CI failure and diagnosis

On R468.1 (`2dcd80b1`), 12 of 13 workflows passed. In
`Injectable Windows Java 8 agent`, the native build and 215/216
CTest cases passed (one optional unsupported JVMTI case was skipped).
The sole `native_agent_attach` Python harness reached all three
attachments and accepted both immediate and eventual duplicate stop
denials, but its final R466 receipt count was only two.

**Root cause:** `tests/attach_smoke.py` launched the disposable JVM
with `stdout=PIPE`, read only the startup READY line, and did not
read further until after `target.terminate()`. The combined log from
20-tick and 120-tick sessions filled the finite Windows anonymous
pipe. The third continuous session reached `NATIVE_SESSION_OPEN_PASS`,
then blocked on the game thread while printing its first native source
receipt. It could not poll the stop event or finish restoration. This
is a harness pipe deadlock, not evidence that the actual original
game's stop lifecycle failed.

## Repair

The test starts a dedicated daemon reader immediately after the
READY admission. It consumes every line of the disposable Java
target's combined stdout/stderr continuously during every subsequent
Attach and hook session. After stop/termination, the main harness
waits for JVM exit and joins the reader through EOF before checking
the complete log. Reader exceptions or incomplete draining fail the
test. Output is bounded by the disposable fixture's finite sessions.
No native production code, injection behavior or module permission
changes.

Keep all earlier assertions: exactly three R466/R467/R468 source
receipts, exact 20/120 frame summaries, continuous accepted >20,
one client-thread continuous stop, 3/3 exact class-bytecode
restorations, and rejected immediate and post-cleanup duplicate
stop commands. Print `R468_2_DISPOSABLE_JVM_STDOUT_DRAIN_PASS`
only after they pass.

This only tests the disposable Windows/JDK8 fixture. Fresh actual
Minecraft 1.8.9 in-world acceptance is still required.
