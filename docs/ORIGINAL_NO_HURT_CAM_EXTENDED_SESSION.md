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
