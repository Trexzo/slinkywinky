# R480 — event-driven original-renderer stop/restore barrier

R478's one-frame source write can fail after modifying the original
`pr.av:int` field. R479 correctly kept a pending MAX-restore obligation,
but its cleanup worker only requested a stop and exited if old-field
restoration was not yet confirmed. Even when the original renderer later
restored that field, the worker would never complete source bytecode
restoration, so the hook remained installed and the JVM gate stayed locked.

R480 adds a **bounded, event-driven second-chance cleanup** to the
separately opted-in original Minecraft 1.8.9 No Hurt Cam action trial.
It does NOT enable any new gameplay module or grant additional
authorization.

The producer-side `OriginalNoHurtCam189RenderHooks.StopReceipt`
now owns a `CountDownLatch`. The external cleanup worker can request
stop, but neither a stop request nor a timeout can signal
acknowledgement. Only `publishRetired()`, on the original renderer
owner thread and AFTER a closed transaction with no pending restoration,
signals the receipt.

The `OriginalNoHurtCam189RenderTrial.Session` separately signals
`ownerReleased` **only after** the exact original player restoration
Port confirms a CLOSED transaction, no pending field restoration, and
the old player's field is no longer MAX. This proof survives a prior
failed action or renderer exception. It is not a successful module
action receipt; an earlier `aborted` state remains permanently failed.
The pending original callback returns to normal renderer execution.

On a failed or timed-out one-frame action, the worker now:
1. Marks the action aborted. It cannot later claim R478 PASS.
2. Requests an owner stop; waits for the exact lease retirement
   acknowledgement, and independently waits for old-player release
   from the original render callback. Both waits use a one-shot latch,
   not polling or fixed sleep loops.
3. Only after both signals and `safeToRestoreSource()` does it run
   the existing SHA-verified R90 original renderer bytecode restoration.
   If restored, it releases the process-wide gate. A recovery emits
   `R480_OWNER_STOP_RESTORED_ACTION_NOT_ACCEPTED`, **not** R478 PASS.
4. If the owner never executes another callback, or either receipt is
   missing, it emits the R478 negative marker and deliberately keeps
   the original hook and action-admission gate in place. It NEVER
   writes player fields from the cleanup worker or pretends a timeout
   implies successful restoration.

The existing disposable Java 8 original-name ASM test now simulates
a real MAX write followed by an invalid old-player field and a genuine
renderer exception. It checks the original Throwable is preserved,
the old transaction remains unretired and the off-thread STOP is not
acknowledged prematurely. After the test fixture's invalid value is
repaired, a **new actual `ave.av→bfk.a(FJ)V` callback** closes and
restores the original player, acknowledges STOP, and releases the
event-driven cleanup worker. An extra frame confirms no stale write.
CTest: `r478_java8_original_one_frame_field_action`.
The fixture prints
`R480_OWNER_STOP_RECOVERY_EVENT_DRIVEN_JAVA8_PASS`.

This is a lifecycle correction to the R478 original-only trial, not
evidence of a real original-game operator run. Permanent No Hurt Cam
enable/disable still requires authenticated original GUI input and a
native module owner ACK; full SlinkyWinky reconstruction remains
incomplete.
