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

## R600–R610: one combined source/native acceptance

The read-only R600 audit verifies the **same local Forge transcript**
contains the original 3-action JNI/GUI source receipts, paired
`FML RenderTick.START/END` and real potion observations, and exactly
four bounded world-input receipt windows (32/64/96/128 ticks). It refuses
missing, duplicated, reordered, cross-world, nonmonotonic or falsely
attested game data, including any source abort/cleanup mismatch.

The **single R606 acceptance command** combines the actual reviewed
reobfuscated JAR and native JNI DLL SHA256 (R565), strict TEMP/offline
profile consents (R546/R562), R553 three-action GUI/action logs,
R600 read-only world-source receipts, and the canonical 66-target
module ledger. This provides one review entry point, not multiple
separate installs or independent application steps.

Example, only if a real, user-controlled isolated R546 session already
exists and the exact reviewed JAR digest is known:

```powershell
python tools/verify_r606_one_pass_isolated_acceptance.py --instance-root "$env:TEMP\slinkywinky-r539-independent-forge-EXACT_SUFFIX" --expected-jar-sha256 "ACTUAL_REVIEWED_64_HEX_SHA" --json-out "$HOME\Downloads\R606-source-evidence.json"
```

Even a `PASS` means **source-log and artifact consistency only**.
The output does **not** prove original standalone-client parity, all
66 gameplay modules, a physical keypress or the identity of a human
operator. CI uses disposable source-shaped files, not user data.

## R611: bounded-source stress and deterministic audit receipts

The same Java 8 source class that receives the new actual Forge
world-input frame is stress-tested for two independently initialized
full **128-frame** lifetimes. CTest validates auto-retirement at the
exact cap, refuses the 129th frame, rejects foreign-thread access,
and checks a deterministic counter-only digest that does not contain
world/player object identity, names or login information.
A passing stress test proves resource admission/teardown behavior,
not client gameplay parity.

## R612–R615: independently auditable masked source events

The 128-frame source collector now records a compact **two-character
hex mask per admitted frame**, containing only target *category*,
nonzero movement, item-use, blindness, positive cooldown and on-ground
flags. It never includes coordinates, item IDs, player names, user
identities or full key state. Every 32-frame snapshot and retirement
receipt contains the bounded mask sequence and a deterministic FNV64
hash. The R600 auditor can independently reconstruct every listed
family counter, its four prefix windows and the retirement hash.
Passing this consistency check does **not** make a forged transcript
a real physical-input or original-client witness.

R616 additionally makes the consolidated source auditor independently
replay those compact **128 per-frame bit masks**. It checks every
32-frame prefix against earlier windows, reconstructs all target,
movement, item-use, blindness, cooldown and grounded counters,
recomputes the FNV64 hash and matches the final retirement receipt.
Adversarial tests reject forged hashes, missing evidence, counter
inconsistencies, reordered prefixes and unknown mask categories.

## R620–R625: genuine real-world C++ Sprint decisions, read-only

The isolated R546 world now has a **separate first-party JNI Sprint
policy owner**. Its native Sprint selection is local to that
read-only owner, not the existing three-action JNI owner whose Sprint
and Anti Debuff modules remain strictly OFF. On every actual Forge
`PlayerTick.END`, the code supplies true Minecraft position, movement,
item-use, GUI, current sprinting state and key-binding-memory state to
the C++ `SprintObservationProbe.observeModules` JNI boundary.

A 128-tick Java8 source lease independently verifies the C++ owner
selected/active state, singleplayer client thread and exact
world/player/input generation. It reports native Sprint *proposals*
and comparisons against Minecraft's key-binding memory, but it
never calls `setSprinting`, rewrites `KeyBinding.pressed` or edits
motion. An actual key-binding-memory read does **not** prove
physical keyboard ownership. Another Java8 test exercises the
real C++ JNI library for 128 source-shaped ticks, with other
native module policies OFF. This advances real-source/native
integration for Sprint without falsely counting gameplay parity.

R629 extends the same end-to-end text validator to the **real C++
Sprint read-only owner**: it requires a distinct first-party JNI owner
startup, exactly 128 source events in the same Forge world epoch as
the input sampler, internally possible proposal/key-memory differences,
and bounded JNI retirement. The original-gameplay status remains
`UNVERIFIED`; this never enables Sprint in Minecraft.

## R631–R634: same-source Sprint and world-input tick join

The separate genuine JNI Sprint source receives the exact movement
and item-use values observed on its Minecraft 1.8.9 client tick. Both
read-only samplers now emit bounded 128-tick compact masks. The Sprint
mask records *key-memory state, native proposal, movement activity and
item-use activity* but no identities or raw coordinates. The combined
audit can reconstruct the native proposal disagreement counts and
independently compare **all 128 movement/item-use flags** against the
separate world-input source mask. A forged, shifted or cross-world
native Sprint source is no longer accepted merely because its
summary counters look plausible.

R635 completes the same-event **Sprint-to-world-source join**:
R600 replays all 128 low-entropy Sprint masks, independently derives
native-proposal, original key-memory, disagreement, movement and
item-use counters, recomputes FNV64 and checks each movement/item-use
bit against the independent Forge world sampler at the **same tick**.
Retirement must contain identical bounded native evidence. Deliberate
native-source forgeries, repaired hashes with shifted input, and
inflated proposal counts are negative tests.

## R665–R688: fifth experimental local effects action, NOT original hook parity

Actual native Anti Debuff policy proposals now drive source-owned
`PotionEffect.duration` and `timeInPortal/prevTimeInPortal` field
writes in an **isolated, separately consented Forge local world**,
through the existing Java 8 source field port. This is a genuine
gameplay effect in the opt-in *Forge experiment*, not evidence that
the original standalone event-18 callback or entire fifth native
module has been reconstructed. Original event18 remains
`UNVERIFIED`. The 66-module full gameplay completion tally is
unchanged.
