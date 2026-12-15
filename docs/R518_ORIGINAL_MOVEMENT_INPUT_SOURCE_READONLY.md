# R518 — authentic original vanilla movement-input source, read-only

The actual obfuscated Mojang Minecraft 1.8.9 classfile ABI, rooted
at the SHA-1 pinned 1.8.9 official JAR, supplies:

- Exact client player: \`bew\` (\`EntityPlayerSP\`)
- \`bew.b:Lbeu;\` — its original \`MovementInput\` object
- \`beu.a:F\` — \`moveStrafe\` / \`field_78902_a\`
- \`beu.b:F\` — \`moveForward\` / \`field_78900_b\`

R518 adds \`OriginalVanillaSprintMovementReader\`, a Java 8 source
binding which requires the exact original player and input classes
from the admitted \`ave\` class loader, with descriptor/type and
nonstatic field checks. It NEVER guesses a field by name across
foreign loaders, casts an unknown or absent input to zero, or
normalizes NaN/infinite/out-of-range floats. Reflection is resolved
once per finite GUI lease, and references are dropped on owner close.

Its only entry from the original client is
\`OriginalVanillaScreenOwnerPort.readSprintMovement\`, which first
checks exact admitted first-party GuiScreen identity, original
client owner thread, same original world object, and the same
original player object. The Java R518 opt-in mode samples this
read-only source **after** the R513 native game observation on
each authentic original \`ave.s()V\` owner tick, using its current
source tick and world generation. Duplicate, backward or foreign
thread/source epoch reads refuse; any failed source read closes
the finite trial rather than silently fabricating movement.

R518's \`OriginalVanillaSprintMovementReader.Snapshot\` contains
only source tick, world generation, forward and strafe values.
\`sprintKeyKnown\` and \`itemUseKnown\` are BOTH **false**.
The adapter has not identified/verified the full original
\`GameSettings.keyBindSprint\` and item-use phase, and MUST
NOT create a native Sprint enable/activation ACK.

All R517's source-verified GUI request admission and its real
native-owner denial on missing authenticated source input remain
unchanged. This is a new strictly read-only diagnostic, not a
Sprint controller toggle, game movement writer or bypass.

## Independent production opt-in

- Attach:
  \`--original-gui-movement-source=6\`
- Original agent:
  \`minecraft-original-guiscreen-movement-source-r518|ABSOLUTE_DLL\`
- Additional explicit consent:
  \`SLINKYWINKY_ORIGINAL_GUI_MOVEMENT_SOURCE_READONLY=1\`

All preceding R510–R517 original-GUI, native-owner and read-only
input consents remain required. The session expires after the
existing six original owner ticks and never claims the first-party
GUI is interactive or the original game was run by GitHub CI.

## Verification

- \`tests/original_189_source_fields_audit.py\` now validates the
  actual original Mojang 1.8.9 JAR's \`bew.b:Lbeu;\`,
  \`beu.a:F\`, \`beu.b:F\` metadata after verifying the exact
  official SHA-1 and JAR length. It emits only a static receipt
  and never commits, exports or uploads the original game JAR.
- Five Python ClassFile metadata variants cover correct type,
  foreign owner, wrong player descriptor, nonfloat movement field
  and missing field.
- Seven new Java 8 source-shaped owner fixtures test actual
  field values, player/world replacement refusal, wrong source
  generation, replay, foreign owner thread, absent input,
  nonfinite/out-of-bounds inputs and cleanup on close.

The fixtures are synthetic Java8 names and DO NOT assert
a successful in-world original Minecraft run. The source-pinned
official Mojang classfile audit validates metadata only.
Remaining genuine original client Sprint blockers: actual
sprint key-state and item-use-phase source observations,
source-authenticated native module mutation and independent
post-apply ACK, and original gameplay effect verification.
The remainder of the 66 registered modules also requires
functional original-runtime integration. PR #5 remains draft.
