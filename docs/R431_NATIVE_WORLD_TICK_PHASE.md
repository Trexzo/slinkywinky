# R431 — native event 16/17/18 tied to the candidate world-update hook

Read-only verification of the private, user-owned archives:

- decrypted files.zip — SHA256 326efa346905370ed1815aba2247d35666008346dd6858262c38070d0f42aea4
- c++_possibly_OpenSlinky-main.zip — SHA256 c06b4c6033e2d19de86bad8f19127b0a3a68cfc496130233ebc9ff29f4540915

Nothing from either archive is published. The original candidate .text matches
SHA256 35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af.

## Independent byte evidence

The original candidate native function at RVA 0x8120 contains these verified
direct calls, in execution order:

| RVA | Action | Call target |
| --- | --- | --- |
| 0x8221 | event 16 | generic dispatcher 0x28480 |
| 0x8229 | intervening rotation stage | 0x29ac0 |
| 0x823b | event 17 | generic dispatcher 0x28480 |
| 0x824b | original world-update stage | 0x248c0 |
| 0x825d | event 18 | generic dispatcher 0x28480 |

The exact bytes from 0x824b to 0x8262 prove the event-18 ID write and
dispatch occur immediately after the world-update direct call returns.
There is no intermediate JNI exception-check branch in these bytes.

## Named source interpretation, not original runtime proof

The separately sourced cleaned OpenSlinky C++ symbol map names:

- fn_8120 = hook_update_entities
- fn_248c0 = update_entities
- fn_28480 = dispatch_event
- fn_29ac0 = request_rotation_reset_if_flagged

Its java_natives_world.cpp implementation describes a WorldClient.updateEntities
call site and dispatches events 16/17 before the helper and event 18 after it.
This helps identify the intended lifecycle phase, but source naming and hook
installer claims remain independently authored reconstructions, not observed
execution of the original commercial client.

Important fidelity discrepancy: the cleaned C++ source inserts an
ExceptionCheck/early-return path between update_entities and event 18.
The exact candidate bytes dispatch event 18 directly following the helper
call, without that check. The cleaned source is not byte-exact at this point.
Do not silently conflate a proposed safety guard with original semantics.

## How to verify

Asset-free CI: python3 tools/verify_r431_world_tick_event_phases.py --selftest

Private read-only reproduction:
python3 tools/verify_r431_world_tick_event_phases.py
  --decrypted-archive "decrypted files.zip"
  --named-source-archive "c++_possibly_OpenSlinky-main.zip"

The private original/source archives passed this check locally, and 26
deliberate opcode, source, and provenance mutations were rejected.

This closes a static source-identity and stage-order research gap, not the
original Minecraft JVM hook, event delivery timing, actual game-thread entry
or standalone injector integration. R416–R421 real-game receipts must remain
labeled synthetic event-18 dispatch until authenticated original runtime
timing is demonstrated.
