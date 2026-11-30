# R382 / R383 — source-backed Anti Debuff field actions (Java 8 / Forge 1.8.9)

**Branch:** PR #2, `integration/openslinky-fd9c592-reference` (draft).
**Not a completed live injectable module.** No source event-18 callback
registration or in-game activation is enabled in the ordinary client.

## Source inspected

The user-provided `OpenSlinky-main.zip`,
`SlinkyClient/src/main/java/dev/slinky/module/render/AntiDebuffModule.java`
was opened directly. Its source is narrow and unambiguous:

- Module category Render/Visual; `listens(int type)` returns
  `type==18` only.
- On a ready player, with setting `blindness` enabled, retrieve
  `getActivePotionEffect(Potion.blindness)`. When non-null, call
  `MinecraftFields.setPotionDuration(effect,0)`.
- Independently, with setting `nausea` enabled, set **both**
  `player.timeInPortal=0.0F` and
  `player.prevTimeInPortal=0.0F`.
- **No restoration** of prior potion duration or portal fields is
  implemented in the archived source; this is intentionally preserved.

The same archive's `MinecraftFields.java` resolves the private
`PotionEffect` int field using the exact candidate names
`duration` and `field_76460_b`. These strings are retained in the
typed Forge port, not guessed from obfuscated offsets.

The native 66-module manager records Anti Debuff in Visual category 2,
event 18, priority 0. Existing C++ controller
`reference_compat/include/slinkywinky/anti_debuff_controller.hpp`
provided only OFFLINE field-write proposals. This milestone adds
first-party executable field writes separately from the native owner.

## R382 — Java 8 real field owner

`java/dev/slinkywinky/AntiDebuffFieldActions.java` provides the
owner-thread-only, event-18 gated field action. It preserves independent
blindness/nausea settings, only writes a blindness effect when present,
refuses duplicate/foreign player ownership in one world generation,
rejects stale world sequences and unverified event slots, and confirms
field values after writes. It does not silently claim to roll back a
partial action or install a fictional restoration callback.

`tests/java/dev/slinkywinky/AntiDebuffFieldActionsSmoke.java` checks
real mutations on disposable Java objects, absent potion effects,
individual setting branches, wrong events, world-generation changes,
unconfirmed writes, foreign threads and no-source-restore retirement.

`tests/run_r382_anti_debuff_java8_field_actions.cmake` registers
`r382_java8_anti_debuff_original_field_actions` in the Java8 JNI
CTest matrix.

## R383 — actual Minecraft 1.8.9 field port

`experimental/forge189/src/main/java/dev/slinkywinky/forge/
ForgeAntiDebuffFieldPort.java` implements the R382 Port with:

- Genuine current `Minecraft`, `WorldClient`, `EntityPlayerSP`,
  `Potion.blindness` and `PotionEffect` objects.
- Source-pinned reflection of the exact duration field name(s), with
  int-type check, and only the original value zero permitted.
- Actual player `timeInPortal` and `prevTimeInPortal` field writes.
- Strict current Minecraft client thread, singleplayer world and
  player identity verification before every access.

The ForgeGradle 2.1 / JDK8 workflow compiles and packages the new class
and verifies it cannot be instantiated from ordinary ForgePreview.

## Next acceptance gate

Determine the **actual source event-18 dispatch phase** and owner from
the user-provided native candidate; reproduce timing/setting behavior in
an isolated real Minecraft 1.8.9 world, then implement the matching
native owner and ClickGUI toggle. Passing the disposable-object Java8
test or compiling the Forge Port is not proof of working gameplay or
commercial original-client parity.
