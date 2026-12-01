# R423 — Verified candidate native event-18 dispatcher (static evidence)

**Scope:** user-supplied candidate binary, private local archive, static analysis only. This does not establish an official Slinky release, true original injector operation or exact Java/Minecraft event phase.

Source archive: "decrypted files.zip". SHA256 of extracted .text:
35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af.
SHA256 of extracted .data:
8aee98d473f5092686ea3ed080828bbb02500e4bbd8d89130a3ce7751176dea5.

## Native dispatch chain

- 0x286BE: event index multiplied by 16 (shift left 4).
- 0x286F0: checks the module's enabled byte before including callback.
- 0x286F7 and 0x28737: load descriptor callback at +0x48 plus event index * 0x10.
- 0x2895E and 0x28995: second callback collection path uses the same slot arithmetic.
- 0x2848C and 0x2848E: read the event ID from an event argument and index the manager's per-event callback table.
- 0x284B0 and 0x284B3: pass the event argument and call an indexed callback pointer.
- 0x28920 and 0x28923: second indirect callback invocation path.
- 0x286AB / 0x2894B: manager update loop spans 27 event indices.

For event 18, 0x48 + (18 * 0x10) = 0x168. At this descriptor offset, candidate Anti Debuff module descriptor RVA 0x2F3860 points to the byte-verified native callback RVA 0x44940. This independently grounds the callback slot relationship found in R422.

**Established:** the candidate DLL contains a generic event callback-list builder, native per-event indirect call path, and an Anti Debuff callback in event slot 18. **Unverified:** that Minecraft generated event 18 in an actual standalone injected session, the exact tick/render order, and 1:1 original behavior.

## Reproduction

Read-only local verification with the private archive:

    python tools/verify_r423_candidate_dispatcher.py --archive "decrypted files.zip"

Public CI asset-free negative controls:

    python tools/verify_r423_candidate_dispatcher.py --selftest

The local candidate passed. All 25 tampering controls passed. Public CI tests only parser behavior, not the private original archive. No proprietary DLL, full disassembly or decrypted section is included in GitHub.

**Next:** trace event-18 producer-to-game-thread mapping and phase against vanilla 1.8.9 lifecycle before claiming original standalone runtime parity. Keep existing Forge R416–R421 simulated-event labeling.
