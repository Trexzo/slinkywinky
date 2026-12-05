# R475 — producer stop request, renderer-owner restoration receipt

The original No Hurt Cam renderer bridge now distinguishes an off-thread
**stop request** from an owner-thread **restoration acknowledgment**.

`OriginalNoHurtCam189RenderHooks.requestStop()` is a synchronized
producer-only operation. It returns an immutable-identity `StopReceipt`
whose `acknowledged()` stays false while any MAX field restore remains
pending. The producer never calls `close()` or changes Minecraft fields.

The next exact `bfk.a(FJ)V` `onEnter` consumes the request, restores
the previously saved `pr.av:int` on its ORIGINAL player and then
acknowledges. If a stop arrives after entry, `onExit` or the ASM
catch-all for the original exception handles restoration. New admission
during an outstanding request is refused. A monitor shared by request
and completion prevents a request racing a final frame from being lost.

If no further original renderer callback arrives, the request remains
unacknowledged. This is intentional: a timeout is NOT evidence that
the previous player field was restored. The future runtime unload
owner must not unload the hook or detach with an outstanding restore.

The existing executable R474 Java 8 test now covers an off-owner stop,
foreign-thread direct-retire rejection, no extra sentinel writes after
request, exact old-field restore on the next renderer callback and
off-thread stop during an original renderer exception. It proves that
the original Throwable is unchanged and that acknowledgment only
follows confirmed cleanup.

The standalone client still has no source-authenticated native module
owner activation. These methods are intentionally package-scoped
outside the ASM `onEnter/onExit/onThrowable` entrypoints. They are a
future integration boundary, NOT an enabled gameplay feature, and the
original Minecraft class is not yet live-woven by production.
