# R422 — Candidate native Anti Debuff callback provenance (static, read-only)

**Status:** tested against the user's three previously supplied ZIP archives on 2026-12-01; no original binary executed. This is candidate-binary **static evidence**, NOT authentic original dispatcher injection or live callback-phase proof.

## Original candidate DLL observations

Source archives: `decrypted files.zip`, `OpenSlinky-main.zip`, `slinky-main.zip`. Only the first contains the candidate native DLL; other two are secondary reconstructed source references. OpenSlinkyPlus is deliberately excluded.

* Candidate DLL `decrypted files/slinky.dll`: 40,210,672 bytes, SHA256 `0809dc167275816e803362318b8679ea0be393f1b39cc94f90c68722544cd441`.
* Exact PE `.text` and independently extracted `slinky2.decrypted/text.bin`: 1,295,174 bytes, SHA256 `35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af`.
* Exact PE `.rdata` and independently extracted `slinky2.decrypted/rdata.bin`: 1,727,316 bytes, SHA256 `61eaa6bad74fd5cf0d374198506ec4f87fa042b5cf673e37ae01e87eb336706a`.
* PE32+ x64 image base `0x180000000`, descriptor RVA `0x2F3860`. The descriptor's first two pointers decode to `Anti Debuff` and `Removes negative visual effects.`; category byte `2` = Visual.
* **At descriptor offset `+0x168` (RVA `0x2F39C8`) the binary contains `0x180044940` — an actual in-image function pointer**. The target 124 instruction bytes `0x44940..0x449BB` have SHA256 `987cdc72e43ad6e046e8e9db32f6a0a4a63baa9bcecbe47a200b796a09860ae9`.
* At native code `0x4494F` and `0x44987`, RIP-relative byte comparisons refer to the distinct blindness and nausea settings at `0x2F3A88` and `0x2F3AA8`. Both values are `1` in the candidate's initial data.
* The exact native code makes calls from `0x44960` -> `0x27960` (potion enum lookup), `0x4496F` -> `0x23C10` (active effect), `0x44982` -> `0x279C0` (write duration zero), `0x4499A` -> `0x23E60` (clear portal float), with tail jump `0x449AF` -> `0x23E90` (clear previous portal float). Those interpretations are corroborated by the supplied C++ source; binary addresses/calls and compare conditions are independently visible in x64 disassembly.

## Derivative semantic source and limits

The older Java archive contains `GameHooks.afterEntities(World)`, which dispatches `new SemanticEvent(18)`, and `AntiDebuffModule.listens(type)` returns `type == 18`. Its callback clears the active blindness effect and sets `timeInPortal`/`prevTimeInPortal` to zero, matching the native candidate's field-operation shape.

The separate C++ archive's `docs/symbol-map.json` labels `logic_44940` as `anti_debuff_on_late_tick`, and its `src/data/data.s` descriptor declares `.quad anti_debuff_on_late_tick` at offset `+0x168`. The candidate DLL's pointer and machine code corroborate this claimed *function location*, rather than accepting the label on faith.

**Not proven by this static evidence:** the authentic original binary's event-18 dispatch ID or callback scheduling, original launcher/injector success, genuine Java source interception, exact 1:1 timing, official release provenance, online operation, or parity of the other original modules. The existing R416–R421 real-game receipts must continue to say `event18=SIMULATED original_injector=NOT_TESTED`.

## Next gate

Recover the *original binary dispatcher callsite* that selects descriptor callback field `+0x168`, and prove its event-to-tick phase relative to Minecraft 1.8.9 world/player lifecycle. Until original dispatch admission is independently demonstrated, the native field bridge must remain opt-in for isolated Forge tests only. Do not copy or execute the 40MB proprietary DLL in the public GitHub repository.

The exact archived candidate/source integrity can be rechecked offline without executing any supplied binary; no claim about official release authenticity is made.
