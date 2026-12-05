# R478 — opt-in original Minecraft 1.8.9 No Hurt Cam ONE-FRAME field action

**New behavior:** The previously read-only original `bfk.a(FJ)V` callback
can now run a separate, EXPLICIT, bounded **single-frame field action
trial** against the exact source-admitted original Minecraft player. It
does NOT enable a sustained No Hurt Cam module, automatic gameplay, a
native ClickGUI toggle, or original SlinkyWinky parity.

## End-to-end source / action boundary

The normal Java 8 and Windows standalone launcher behavior remains
unchanged. The trial is exposed ONLY as the separate operator command
`--no-hurt-cam-render-action=1`, requiring all four environment flags
`SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL=1`,
`SLINKYWINKY_NO_HURT_CAM_CANARY=1`,
`SLINKYWINKY_RENDER_PREFLIGHT=1` and
`SLINKYWINKY_RENDER_CALLBACK=1`.

The recommended supervised external acceptance flow is
`tests/original_189_live_render_acceptance.py --mode action-trial`
(default PLAN ONLY; `--execute` is an explicit operator decision).
That exact-PID/birth, original-JAR SHA-1/SHA-256 and fresh-JVM-stdout
harness requires successful independent R73 source preflight, R75
render callback and R476/R477 **read-only original player-field canary**
before attempting the R478 action in the SAME original process.

The Java agent then performs R73's exact original loaded `ave` and
`bfk` class/source admission and callback loader visibility. Only
after verification does it install the SAME memory-only R473 ASM
exception-safe `bfk.a(FJ)V` transformer.

A one-frame `OriginalNoHurtCam189RenderTrial.Session` is armed, but
**no player reference or field write is captured on the Attach thread**.
On the admitted real source-shaped `ave.av→bfk.a(FJ)V` callsite,
the render owner itself binds `OriginalNoHurtCam189Port` and checks
the active world, exact `ave.h:bew` player and `pr.av:int` value.
A pre-existing MAX sentinel is rejected without writes.

Only within this exact renderer callback does the new trial admit a
`OriginalNoHurtCam189RenderTransaction` with `maxFrames=1`.
The original pre-render path writes the MAX sentinel, the existing
Mojang renderer BODY runs between callbacks, and the post-render path
restores the saved original field on the old player BEFORE the
original `RETURN`. The bridge verifies one pre/post receipt,
original thread, matching world/player and restored initial value
before treating it as success. The session is then permanently
consumed; new render frames cannot re-enable it.

Unexpected original JVM Throwable: run the existing catch-all,
restore the saved field, preserve the original Throwable, mark the
one-frame trial as FAILED. World replacement and conflicting
sentinel are also fail-closed. A cross-thread stop request cannot
fake an acknowledged restoration.

The old source bytecode is restored only AFTER the changing ASM
transformer was removed and the game field was confirmed safe.
If an action may still have the MAX sentinel pending at timeout
or exception, do NOT retransform or release the shared hook gate.
Instead request exact-owner cleanup on its next callback, retain
the original source hook and emit an explicit negative marker.
A pending action never qualifies for another attach.

## Verification

A new executable Java 8 CTest
`r478_java8_original_one_frame_field_action` runs the SAME real ASM
method transformation on disposable original-name classes. It
checks an actual MAX value INSIDE the synthetic original renderer
body, old-player restore BEFORE the method returns, one-frame-only
admission, a concurrent read-only-canary refusal, a second-trial
refusal, exception restoration and preservation of the Throwable,
and refusal of an existing foreign MAX field.

The supervised manual acceptance requires exact ordered *fresh*
target-JVM lines:

```
R478_ORIGINAL_RENDERER_RESTORE_PASS
R478_ORIGINAL_NO_HURT_CAM_ONE_FRAME_ACTION_PASS entered=1 paired=1 restored=exact source=ave.h:bew.pr.av
R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS
```

The external action receipt is the **source/admission and transaction
state report**, not a physical user-viewable gameplay screenshot.
Tests reject duplicate, stale, reordered, wrong-quantity, wrong
field-source and fake pass-like text and every negative restoration
marker.

**Current constraints:** No live original-JVM R478 operator result is
claimed without running the accepted workflow. No native GUI-owned
selection, no indefinitely held original No Hurt Cam state, no other
gameplay modules activated and no automated attach. The boolean
`OriginalNoHurtCam189RenderHooks.admit` remains an internal interim
gate: for this *explicit operator trial only* its meaning is NOT
native GUI authorization. A future persistent No Hurt Cam module
must replace this interim command authorization with a genuine
source-stamped GUI request and native module owner ACK, plus
world unload/disable/reconnect tests. Draft PR #5 is not a
finished reconstructed client.
