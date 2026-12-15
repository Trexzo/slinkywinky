# R519 — source-authenticated vanilla sprint keybinding memory

The original Mojang 1.8.9 obfuscated class names and field
descriptors come from the SHA-1 pinned 1.8.9 official JAR,
not assumed from a Forge-named client:

- \`ave.t:Lavh;\` — exact original client game settings
- \`avh.ae:Lavb;\` — exact original Sprint key binding
- \`avb.h:Z\` — \`KeyBinding.pressed\`, the game's memory bit
- \`avb.d:Ljava/lang/String;\` — internal translation key, which
  must match the exact canonical \`key.sprint\` string

\`OriginalVanillaSprintKeyReader\` binds to the admitted original
game class and its exact class loader. Both game settings and the
Sprint key object are retained solely for an isolated, bounded
first-party GUI session and MUST remain identical on subsequent
game-owner ticks. A changed class loader, foreign owner thread,
replaced settings/key object, missing sprint binding, unexpected
name, stale source tick or decreasing world generation refuses.
The private translation-key field is accessed only through
the specifically audited source field; there is no loose
name guessing or any alternative-key fallback.

The actual original \`ave.s()V\` owner tick first authenticates
the source C++ observation owner, then the R518 movement input
\`bew.b -> beu.a/b\`, and only then R519 samples the Sprint
keybinding memory bit with an identical source tick/generation.
A failed key input read closes the finite GUI lease, rather than
assuming the user is pressing or releasing the Sprint key.

**The Sprint keybinding's Java memory bit is NOT proof of a
physical key press, exclusive keyboard ownership, actual GUI
input suppression or permission to write a game field.** The
\`itemUseKnown\` field remains explicitly false. The native
R517 original owner still DENIES Sprint enable requests because
item-use and physical-input authority have not been verified.
No KeyBinding.pressed write, player.setSprinting call,
movement override or event interception was added.

## Independent production opt-in

- Attach: \`--original-gui-sprint-key-source=6\`
- Agent:
  \`minecraft-original-guiscreen-sprint-key-source-r519|ABSOLUTE_DLL\`
- Additional explicit consent:
  \`SLINKYWINKY_ORIGINAL_GUI_SPRINT_KEY_SOURCE_READONLY=1\`

All original GUI and native-owner R510–R518 consents continue to
be independently required. The source trial still expires within
the same bounded original game-owner window.

## Verification

- Official Mojang ClassFile audit independently verifies all
  above names/descriptors, after checking the exact canonical
  1.8.9 JAR size and SHA-1, and never redistributes the JAR.
- Five independent synthetic Python negative-controls reject
  forged owners, incorrect descriptors and missing fields.
- Nine isolated Java 8 original-name fixtures check true/false
  key source state, source-tick replay, foreign thread, wrong
  world/player object, changed label, key object replacement,
  null key and full source-owned cleanup.

These Java fixtures use fake original-name classes; GitHub
cannot claim the original Minecraft game ran just because
Java and JNI compile. Full parity remains unavailable until
item-use source evidence, physical/game input ownership,
genuine game-thread native module application and independent
post-apply acknowledgement are demonstrated. Many other
registered modules remain disconnected from original gameplay.
Draft PR #5 remains unmerged and the module is disabled.
