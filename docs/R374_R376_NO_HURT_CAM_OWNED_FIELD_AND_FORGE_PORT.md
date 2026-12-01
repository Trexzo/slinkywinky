# R374–R376 — No Hurt Cam actual field action, safe player handoff, Forge 1.8.9 port

**Branch:** PR #2 `integration/openslinky-fd9c592-reference` (draft, unmerged).
**Scope:** Java 8 field-action implementation and typed, *inactive* Forge 1.8.9
adapter. Not automatically loaded into the original injected client.

## Reference provenance

This milestone re-examined two user-provided Library archives:

1. `OpenSlinky-main.zip`,
   `OpenSlinky-main/SlinkyClient/src/main/java/dev/slinky/module/render/NoHurtCamModule.java`.
   The older reconstructed Java reference's `applyPreRender`:
   - Calls `restore()` on the previously changed player when the player
     identity differs, then selects the new player.
   - Applies a sentinel `Integer.MAX_VALUE` to
     `EntityLivingBase.maxHurtTime`.
   - Preserves the first saved nonsentinel value while the sentinel holds,
     but updates the saved baseline if another writer supplies a new
     nonsentinel value.
   - Restores that saved value on disable/world unload **only when the current
     field is still the sentinel**, so it does not overwrite competing writes.
2. `decrypted files.zip`, `decrypted files/re/modules_real.json`:
   `No Hurt Cam` is a Visual (category 2) registered descriptor, originally
   disabled, with **zero ordinary native callback subscriptions**.
   `decrypted files/src/gen/` has no `mod_no_hurt_cam.cpp`.
   This confirms registration, **not** original native pre-render scheduling.

The archived Java project shares recovered binary lineage but is *not*
independently authenticated as a signed original. It is therefore a
**Java-reference reconstruction**, not automatically 1:1 original native code.

## R374: executable Java 8 field actions

`java/dev/slinkywinky/NoHurtCamFieldActions.java` introduces an
owner-thread-only field Port with explicit world/player identities.
It performs actual `readMaxHurtTime`/`writeMaxHurtTime` operations,
not just a C++ proposal. Its opt-in inputs require:

- A nonzero world generation, an authorized owner, and an independently
  verified pre-render phase.
- A stable matching player/world identity for repeat frames and release.
- An independently verified same-owner release at disable/world unload.
- The sentinel must be read back after writing; restoration must be
  read back after writing. A failed operation retains its cleanup lease.
- No write on absent consent, wrong phase, wrong thread, stale target,
  invalid negative field, closed owner, or unknown new player.
- An external nonsentinel update is never overwritten by cleanup.

`tests/java/dev/slinkywinky/NoHurtCamFieldActionsSmoke.java` drives
real field mutations against disposable ports, including repeated frames,
in-flight external modifications, owner identity changes, failed writes,
failed restorations and closed/foreign-thread rejection.

## R375: exact Java reference order on player replacement

The new `handoffPreRender(previous, previousGeneration, incoming,
nextGeneration, ...)` verifies *both* source identities, restores the old
player first, then applies the sentinel to the new player. If old cleanup
fails, no new-player write occurs, and the old lease stays outstanding.
An unverified render phase cannot authorize a transfer.

This closes a known divergence from the archived Java implementation while
retaining explicit fail-closed permission and identity constraints. An
identical player/generation retains its original saved baseline.

## R376: actual Forge 1.8.9 typed target

`experimental/forge189/src/main/java/dev/slinkywinky/forge/
ForgeNoHurtCamFieldPort.java` implements the action Port using **real**
`Minecraft`, `WorldClient`, `EntityPlayerSP`, and the deobfuscated
`maxHurtTime` field. It captures the current Minecraft client thread and
world/player identities, and rejects stale targets after a world swap.
It does not register events or instantiate a No Hurt Cam owner by default.

`.github/workflows/forge189.yml` now builds/packages the new classes
when their sources change and refuses unexpected default activation from
`ForgePreview`.

## R377 — restoration-only old-player lease

A real Forge world/player switch makes the original active
`ForgeNoHurtCamFieldPort` stale. Restoring through that active Port would
rightly be denied, even though the older Java reference restores its former
`changedEntity`.

`ForgeNoHurtCamFieldPort.restorationOnly()` now captures a distinct
`NoHurtCamFieldActions.Port` while the old player is still current.
After a world switch, this lease retains **only** the old player/world
identity on the original owning thread. It can restore a nonnegative,
nonsentinel saved value **only while the old field is still MAX**; it
cannot apply MAX to a stale player or overwrite a competing nonsentinel
value. Its only intended caller is the R375 verified old-player cleanup
handoff before a new player's pre-render action.

The Java8 regression exercises this order on disposable identity-bound
targets and refuses a synthetic sentinel write from a cleanup-only port.
Forge CI verifies the nested restoration port is packaged, the restricted
write checks exist and no default ForgePreview activation is registered.
This is a **capability** for lifecycle cleanup, not proof that the original
injected client currently invokes it.

## Automated acceptance and limitations

CMake registers `r374_java8_no_hurt_cam_owned_field_restoration` when
JNI/Java tests are enabled, also requiring R375's source-ordered handoff
receipts. ForgeGradle 2.1 / Java 8 compiles the typed 1.8.9 field adapter.
On the final commit, inspect these workflows before claiming PASS;
R377 also requires `R377_STALE_PLAYER_RESTORATION_ONLY_PORT_PASS`.

**Not implemented**: an attested original Minecraft 1.8.9 native pre-render
hook, original binary event ordering, selection through the injected
ClickGUI, verified client-side game action and undo on real disconnection.
The original native module has no ordinary event-slot subscription,
so it is incorrect to invent one for the replay event bridge.

**Next integration gate**: prove and lease the original render callsite and
client owner, then test scoped enable/disable, old-player restoration,
world unload and disposal on an isolated actual client. Do not equate
successful fake-port tests or Forge source compilation with 1:1 fidelity.
