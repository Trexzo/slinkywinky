# R386 — real Forge 1.8.9 Anti Debuff field acceptance

**Status: PASS**, GitHub Actions run [46501176593](https://github.com/Trexzo/slinkywinky/actions/runs/46501176593),
commit `a0397dd77acc5941006aa0c75c641a2fbf58fc3c` (30 November 2026).
This is an isolated Minecraft 1.8.9 ForgeGradle **development client**,
not the production standalone injected native Slinky.

## Source and execution

The archived original Java AntiDebuffModule listens to source event 18.
When `blindness` is selected, it clears the actual blindness effect's duration.
When `nausea` is selected, it clears the player's `timeInPortal` and
`prevTimeInPortal`. The two settings are independent. The original source
does **not** restore the old values on disable.

R382 implements these actions in `AntiDebuffFieldActions`; R383 supplies
`ForgeAntiDebuffFieldPort` for actual 1.8.9 world/player/potion fields.
R386 adds `ForgeAntiDebuffWorldTrial` and a dedicated
`.github/workflows/r386-real-forge-anti-debuff.yml` workflow.

The CI workflow runs a genuine Java 8 / ForgeGradle 2.1 Minecraft 1.8.9
singleplayer client on a software-rendered Xvfb screen, with a temporary
game directory, a fixed dummy offline account, exclusive trial JVM
properties and automatic exit on completion.

## Original game log receipts

Each receipt below appeared **once and in order** in the real Minecraft
client process, and the verifier rejected missing, duplicated, reordered
or failure markers:

1. `R386_ANTI_DEBUFF_TEMP_GATE_PASS`
2. `R386_LOCAL_WORLD_REQUESTED`
3. `R386_LOCAL_WORLD_READY`
4. `R386_REAL_BOTH_FIELD_WRITES_PASS`: actual blindness duration became
   0; actual portal and previous-portal fields became 0.
5. `R386_REAL_BLINDNESS_ONLY_PASS`: blindness cleared while portal
   fields retained their seeded nonzero values.
6. `R386_REAL_NAUSEA_ONLY_PASS`: portal fields cleared without
   requiring an active blindness effect.
7. `R386_REAL_REFUSAL_AND_RETIRE_PASS phases=4 sourceEvent18=SIMULATED nativeInjector=NOT_TESTED`:
   deselected module, wrong source event and unauthenticated event
   performed no writes, then the owner retired.
8. `R386_DEV_CLIENT_CLEAN_EXIT_AFTER_PROOF_PASS`

The runtime emitted `BUILD SUCCESSFUL` followed by
`R386_REAL_FORGE_189_ANTI_DEBUFF_FIELD_ACCEPTANCE_PASS` and
`R386_FIELD_PHASES=4`.

Legacy Forge client startup also emitted nonfatal diagnostics for OpenAL
and unsigned development binaries. These were **not** Anti Debuff test
failures; the required game-world field receipts and clean application
exit were observed.

## Limits and next step

The test deliberately **simulates admission of event 18** at the
actual Minecraft client tick callback. It does NOT prove the private
original binary's event-18 dispatch phase, callback ordering, or its
standalone Java 8 attached/native owner path. It does not test physical
keyboard/mouse input, multiplayer, the 66-module manager integration,
or original-client ClickGUI. Do not mark the original Slinky module
100% complete on the strength of this controlled field trial.

Next: authenticate the original event-18 owner/timing against the
candidate private source; connect the checked `AntiDebuffFieldActions`
to the native module manager and acknowledged GUI owner (not preview
state); verify enabled, disabled, world-change and teardown behavior
in a controlled injected original Minecraft session. Keep PR #2
draft and PR #1 unmerged until these admission and lifecycle gates
have passed.
