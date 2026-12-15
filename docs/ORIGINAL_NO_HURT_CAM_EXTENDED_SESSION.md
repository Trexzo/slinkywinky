# Original Minecraft 1.8.9 No Hurt Cam — extended direct-inject action

R1230 makes the existing exact-original, field-writing No Hurt Cam
renderer action available as one **operator-opted 36000-render-frame
session**. This changes game state only through the already-tested
original renderer owner on the original obfuscated ave/bfk source; it
is not a Forge source substitute or an offline module decision.

Launch flag: `--no-hurt-cam-render-action=36000`.
It requires all existing field-action permissions plus
`SLINKYWINKY_NO_HURT_CAM_LONG_SESSION=1`.
The original one/eight-frame interfaces are unchanged.

Cooperative stop: a SECOND attach using
`--no-hurt-cam-render-stop` asks the existing original renderer lease
to stop. The foreign attach thread cannot restore the old player's
maxHurtTime; only the next previously-admitted renderer callback may
restore it and acknowledge closure. The launcher prints
`restore=NOT_ACKNOWLEDGED_BY_ATTACH` even after a successful stop
request. If the renderer disappears before cleanup, the original hook
and admission gate remain locked rather than pretending restoration.

At 36000 frames the session restores automatically. The source cleanup
worker has a 3600-second maximum event window, and checks original
field cleanup before removing the hook. This represents one direct
functional integration, NOT a completed 66-module injectable. R482
Java8 source-shaped tests now exercise 120 repeated field action frames,
foreign stop, same-render-thread release and post-stop no-write.
**Real game acceptance has not been demonstrated by these synthetic tests.**

## R1231 stop lifecycle and real agent entry

A second stop request is now refused while the first is unresolved;
the test invokes `InstrumentationProbe.agentmain(...stop-r1230)` from
a separate thread, checks old-player MAX remains held until the
next renderer frame, denies a duplicate stop, then confirms exact
owner-only restoration. A successful early STOP is reported as
`R1231_ORIGINAL_LONG_SESSION_STOP_RESTORED_PASS` after the source
cleanup worker independently confirms restoration, but never as
completion of the entire 36000-frame action. These are Java 8
original-shaped fixtures, not a live game confirmation.

## R1232 source-render F7 STOP shortcut

For the explicit 36,000-frame original-renderer mode, the injector
loads the Minecraft game's own LWJGL2 `Keyboard.KEY_F7` constant
and observes `Keyboard.isKeyDown` **without consuming an event**.
The original render owner must first see F7 **released** before a
fresh press will request STOP. The same renderer callback then
restores the original player's saved field. An invalid keyboard read
requests an immediate owner-only STOP; an off-thread injector never
writes the game field. The shortcut is inactive for the legacy 1/8
frame trials. R482 synthetic JVM tests cover pre-held F7, release,
fresh rising edge and failed-key restoration.

The preview ZIP additionally includes
`slinkywinky_no_hurt_cam.ps1`. Its explicit `start/stop` actions
temporarily set the required environment flags and invoke the
standard Windows loader. This is an opt-in experimental original
module path, NOT normal ClickGUI-controlled 66-module parity.
