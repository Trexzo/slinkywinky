# R470 — bounded original-name No Hurt Cam render transaction

R469 introduced the SHA-pinned Minecraft 1.8.9 `pr.av:int` field
adapter. R470 joins that adapter with the real
`NoHurtCamFieldActions` write/restore controller in a bounded,
client-render-thread-only transaction.

## Actual implementation

- Both pre- and post-render entry points require the exact original
  `ave.av() → bfk.a(FJ)V` stack with the existing R75
  `RenderFrameGate.hasOriginalCallsite`.
- Pre-render requires separate externally authenticated action
  permission and native owner selection; source stack alone never
  enables a feature.
- The previous `maxHurtTime` value is saved and MAX sentinel written
  for only a 1–60 frame window. On final frame or explicit disable,
  its exact previous value is restored and the transaction retired.
- If Minecraft changes world/player during a frame, the live Port
  rejects the stale binding. A separate restoration-only Port may
  restore our own MAX sentinel on the OLD player without writing to
  the new player. This special Port refuses writing another sentinel.
- Unverified callsite, no permission, closed session and stale epoch
  cannot claim active gameplay. A failed cleanup is not acknowledged.

## Executable Java 8 test

The existing R469 disposable original-name fixture now generates
`ave.av()` that calls `bfk.a(FJ)V`. The latter invokes the R470
Java callbacks on the same thread. This is a true Java call stack
with the actual source names, not an invented StackTraceElement
array. It runs the original field adapter and action controller
through three render pairs and checks exact restoration, refusal
without permission, world swap during a frame, and module disable
while the sentinel is held.

CTest:
`r470_original_no_hurt_cam_render_pair_java8`

## Remaining before actual client use

The standalone original Minecraft injector does NOT currently
call this class. In-world enabling still requires independently
authenticated original `bfk` entry/exit weaving (including
exceptional exits), native ClickGUI/module-owner acknowledgement
and guaranteed same-thread cleanup across unload and world
changes. This fixture is not a real Mojang runtime acceptance
and proves no commercial Slinky parity. All modules remain
disabled by default in the original standalone injector.
