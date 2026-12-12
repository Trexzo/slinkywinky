# R469 — source-checked original vanilla 1.8.9 No Hurt Cam field Port

This is a **real, reversible field writer implementation**, but NOT
a deployed No Hurt Cam gameplay module or a claimed live Minecraft pass.

## Source and first-party action

The independently audited Minecraft 1.8.9 field
`EntityLivingBase.maxHurtTime` is `pr.av:I`
(SRG `field_70738_aO`). Extend the SHA-1-gated Mojang source audit
and malformed ClassFile tests: wrong type or missing field must fail.

New `OriginalNoHurtCam189Port` binds to the same admitted, original
`ave.A()` singleton and `ave.f` world / `ave.h:bew` local player
used by the Java 8 injector. It verifies the original loader, declaring
classes, public member shapes, `bew` inheritance from `pr`, and the
exact `pr.av:int` field. It captures the current world/player, rejects
a foreign thread, and refuses stale world/player identity before
every field read/write. There are no game class compile dependencies.

The existing first-party `NoHurtCamFieldActions` owns the separate
explicit action permission, pre-render verification, saved original
value, sentinel write and exact field restoration on disable. The
new port and action controller are compiled into the standalone
Java 8 instrument JAR, but **no production entry point calls them**.
They cannot enable the feature, intercept input or identify the render
event on their own.

A new Java 8 CTest creates isolated original-name ClassFiles in memory
(never ships the fixture), verifies a real `int` write through the
`NoHurtCamFieldActions` controller, exact restoration, refusal with
no authority, world identity swap (retaining the old restore
obligation), foreign-thread rejection, wrong loader and missing/wrong
`pr.av` field types.

## Remaining integration gates

- Authenticate the original vanilla `bfk.a(FJ)V` pre-render phase,
  prove the matching later release owner on actual 1.8.9 render
  callbacks and restore after all class retransform/stop paths.
- Route one verified original ClickGUI enable request through the
  native module owner to this action port; do **not** substitute a
  demo/preview toggle or an unverified Windows keyboard event.
- Verify start/disable/leave/unload with actual original-client
  in-world camera effect and bytecode restore. The existing R381
  Forge actual-game six-frame trial does not prove standalone parity.
- Keep this module absent from source-authoritative `active_in_world`
  and ArrayList until those tests pass. No other module is claimed.

The No Hurt Cam controller is an archived candidate-source model,
not proof of parity with the commercial original.
