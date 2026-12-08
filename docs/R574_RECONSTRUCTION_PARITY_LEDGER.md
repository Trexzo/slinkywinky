# R574 — source-to-gameplay reconstruction ledger

The native decrypted-binary pointer table contains **66 target modules**,
while the combined reference inventory includes **67 candidate descriptors**.
`chest_stealer` is descriptor-only and **not** a 67th target. The accepted
per-category source inventory is Block 7, Combat 17, Move 10, Utility 18
and Visual 15 (including the excluded descriptor). The executable ledger
parses the canonical [MODULE_MATRIX](MODULE_MATRIX.md) and refuses
unexpected additions, deletions, category changes and duplicate modules.

The ledger marks six modules as **source integration candidates** because
the repository contains first-party source/JNI/Forge paths:
No Jump Delay, No Slow, No Hit Delay, Anti Debuff, No Hurt Cam and Sprint.
This is NOT six fully reconstructed gameplay modules. Every row still
reports `original_gameplay_parity_verified=false`, because neither
first-party Forge fixtures nor simulated dispatch prove original standalone
runtime equivalence. There is no automatic promotion from a passing unit
test to the original-gameplay state.

The generated JSON is deterministic and includes each target module,
its candidate stage, original matrix next-fidelity check, source path
inventory and explicit unverified/unsupported acceptance flags.

To inspect the whole target in one run:

```powershell
python tools/audit_r574_reconstruction_parity.py --json-out R574-parity-ledger.json
```

This does not install or launch Minecraft, mutate source data or access
any original executable. The CI mutation suite refuses fabricated
completion, removed modules and missing integration sources.

**Required next acceptance stages:** authenticate each module's original
runtime event hook; implement compatible native JNI and source-bound
field action; original GUI/setting provenance; actual in-game and
world-transition behavior; compare against original client traces; then
independent per-module signoff. Until all 66 stages are genuinely proven,
the PR stays a reconstruction candidate.

## R581–R584: parallel renderer/potion source evidence

The R546 source session now reads actual `FML RenderTick.START/END`
maxHurtTime and `FML PlayerTick.END` potion/portal observations.
Both are read-only and use an explicit Java8 same-world, client-thread,
monotonic source lease. No Hurt Cam field writes and native Anti Debuff
event18 remain separately gated, not silently switched ON. These are
additional genuine Forge source paths, NOT original standalone runtime
parity.

The pinned source inventory links both candidate module rows to this
new observer, while CI checks its source contract, negative mutation
cases and Java 8 source-fence smoke. A single optional GitHub Actions
artifact includes the **66-module parity ledger**, its SHA256 and the
integrated source notes. That artifact is documentation, not a game
installer or verified full reconstruction.

## R586–R590: one actual-world read-only input/target evidence stream

The R546 extra-consented isolated Forge session can now capture a
**bounded 128-tick source timeline**, in addition to its three separately
authorized gameplay controls. It derives genuine `PlayerTick.END`
original-client data from the currently owned player and world:
movement forward/strafe, actual position/on-ground state, held item and
item-use, original cached `objectMouseOver` block/entity target ray,
player-health/potion state, and a **read-only** jump cooldown field.

The source is useful for candidate module families (Sprint, Strafe,
No Slow, No Jump Delay, Aim Assist, Reach, Weapons, Clutch, Anti Debuff)
but it does not request, enable or execute any of those modules.
All frames are single-source, thread/world/player/epoch checked and
finite/bounded. The local read-only sampler retires after 128 admitted
ticks and emits a compact count/digest receipt, with no usernames or
world/save contents. The same Java8 class runs negative integration
tests for stale/forged world owners and malformed source values.

## R586–R599: separate source signals from actual gameplay parity

The new **128-frame bounded** Forge 1.8.9 client-world sampler uses
read-only source fields from the actual current player and cached
mouseover target. It samples forward/strafe, grounded state, held item,
use state, health, blindness, jump cooldown and block/entity distance.
The same native source observations can inform the future study of
**eight** additional module families: Aim Assist, Reach, Weapons,
Clutch, Strafe, Auto Tool, Ghost Hand and Fast Place.

The R574 ledger records these eight as
`world_source_observation_only` with their exact signal names and
source paths, **not** as reconstructed or gameplay-enabled modules.
The previous six source-integration candidates retain their
separate status. No candidate is promoted to original gameplay parity.
R596 CI rejects bypassed source ownership, fabricated input, target
and item-use values, outgoing writes, missing module test registration,
and a falsely verified original-client report.
