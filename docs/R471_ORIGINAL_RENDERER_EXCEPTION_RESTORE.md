# R471 — No Hurt Cam exception-safe renderer restoration

R470 admitted ordinary original-name `ave.av→bfk.a(FJ)V` render pairs.
R471 adds a bounded, owner-thread-only `exceptionalExit` boundary
to `OriginalNoHurtCam189RenderTransaction`: it requires the
actual source-callsite stack, same generation, a pending pre-render
sentinel and the original thrown `Throwable`. It restores the
source-owned old player's field through the restoration-only port,
then leaves the renderer's original exception untouched.

The executable Java8 fixture now has a catch-all `bfk.a`
exception handler with an explicit StackMap frame and a rethrow.
The handler runs when the synthetic renderer body throws
implicitly (not at a normal RETURN), passes the original
exception to the restoration transaction and rethrows the
SAME Throwable object. Test variants exercise ordinary player,
a world replaced between entry/exception, and a no-permission
exception where no field was ever written.

If release itself fails, the transaction does not claim success:
the original throwable acquires the cleanup failure as a
suppressed exception and the pending cleanup obligation remains
held. A future real production callback owner must surface such
a failure and refuse another attach.

This is a safety prerequisite. Production Minecraft's
`bfk.a(FJ)V` bytecode has NOT yet been changed to install
this catch-all or activate No Hurt Cam; no original gameplay
parity or ClickGUI authorization is claimed.
