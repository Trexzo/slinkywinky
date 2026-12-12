# R433 — original conditional rotation phase after event 18

This is **read-only evidence** from the user's decrypted candidate section
and the independently reconstructed named OpenSlinky source. No private binary
or decrypted code is distributed.

## Original .text branch and call chronology

R431 recovered native events 16 → 17 → world update → 18 inside
\`hook_update_entities\` at candidate RVA 0x8120. After event 18, the **same
function** performs:

| RVA | Instruction / verified target |
| --- | --- |
| 0x8262 | Call 0x29F80 (named \`is_silent_rotation_active\`) |
| 0x826B / 0x827C | Choose silent or live entity rotation |
| 0x828B | Prepare event ID 13 |
| 0x8290 | Call 0x284D0 (named \`is_event_handled\`) |
| 0x8297 | Conditional jump to 0x82A3 (event13 dispatch path) |
| 0x82A1 | Other branch jumps to 0x82EA, skipping event13 dispatch |
| 0x82BE | Construct native event object with ID 13 |
| 0x82D3 | Call generic dispatcher 0x28480 for event13 |
| 0x82F3 | Apply rotation via native helper 0x29D90 |
| 0x8305 | Set player rotation-active state via helper 0x29950 |

The \`is_event_handled(13)\` nonzero return path skips creation and
dispatch of event13 and clears the three rotation flags; the zero-return
path dispatches event13 and reads its modified rotation/flags.
**Do not turn this conditional event into an unconditional per-tick dispatch.**

The names are from the independently reconstructed
\`OpenSlinky-main/docs/symbol-map.json\`, not original candidate debug
symbols. Source \`java_natives_world.cpp\` confirms corresponding
conditional source-level order. The original source-identity/binary
provenance and event16/17/18 gates are checked by R431/R432 separately.

## Reproduction

Public asset-free CI:

    python3 tools/verify_r433_post_update_rotation_phase.py --selftest

Exact private archives, read-only:

    python3 tools/verify_r433_post_update_rotation_phase.py \
      --decrypted-archive "decrypted files.zip" \
      --named-source-archive "c++_possibly_OpenSlinky-main.zip"

The original archive pair passed the verifier locally, and 29 deliberate
opcode/branch/source/identity mutations were rejected. This establishes
candidate native code structure, **not** a live Minecraft tick phase,
successful original JNI class transformation, or real standalone-client parity.
