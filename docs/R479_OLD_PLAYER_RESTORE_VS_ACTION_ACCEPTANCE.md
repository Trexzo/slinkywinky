# R479 — original No Hurt Cam old-player cleanup is not gameplay success

R478's one-frame original-render trial uncovered an important lifecycle
distinction. While the original `bfk.a(FJ)V` method is executing,
Minecraft can replace its active `ave.f` world or `ave.h:bew` player.
The original render transaction may correctly restore `pr.av:int` on
the OLD saved player, yet the live Port intentionally refuses a later
read from the stale world. Previously this produced a trial failure and
could leave the process-wide instrumentation gate retained even though
the field had already been safely restored.

R479 makes two independent render-owner-only decisions:

1. **Source can safely detach:** the original transaction is CLOSED,
   reports no pending field restoration, and the old-player
   `restorationPort()` reads a non-MAX value. In particular, if another
   writer changed the field to a different legitimate non-MAX value,
   that value must be preserved; no retroactive overwrite with our
   saved baseline is permitted.
2. **The requested action succeeded:** in addition to the verified old
   field release, the final old-player value EXACTLY equals the saved
   initial value, there was one successful source-paired pre/post frame,
   and the original `ave` world/player identity remained unchanged.

A change of world makes (1) true but (2) false: clean up the hook, do
NOT claim `R478_ORIGINAL_NO_HURT_CAM_ONE_FRAME_ACTION_PASS`.
A foreign writer's non-MAX value likewise permits detachment but never
an action-success receipt. A still-MAX or otherwise unreadable old
field leaves (1) false and preserves the exclusive restoration lock.

The `OriginalNoHurtCam189RenderHooks.onExit` bridge also handles a
`postFrame=false` transaction that is already CLOSED with no pending
restore, instead of throwing a NEW `IllegalStateException` into
Minecraft's otherwise normal frame and retaining a stale lease. The
R473 ASM exception catch-all remains active for genuinely unresolved
cleanup and never masks a real original renderer failure.

The executable Java 8 original-name ASM test extends
`r478_java8_original_one_frame_field_action` with:
- world replacement DURING an actual source-shaped render body;
- world replacement followed by an original JVM renderer exception,
  retaining the exact original Throwable without extra suppression;
- an independent writer changing the saved player's field to 37
  during rendering, which the cleanup is forbidden to overwrite;
- the original one-frame pass, invalid foreign MAX and exception
  cases from R478.

Acceptance for the new negative paths emits the synthetic-only marker
`R479_OLD_PLAYER_RESTORE_VS_ACTION_ACCEPTANCE_PASS`.
No additional operator command, gameplay privilege or persistent
No Hurt Cam action is added. A successful CI test remains a
disposable Java8 JVM result, NOT proof of live original-client runtime
or ClickGUI ownership. Draft PR #5 remains incomplete.
