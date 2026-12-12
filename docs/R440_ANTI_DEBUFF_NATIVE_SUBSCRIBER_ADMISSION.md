# R440 — native Anti Debuff event-18 subscriber identity through the field boundary

**Scope:** first-party, disposable Forge 1.8.9 single-player acceptance only. This is not a production Slinky DLL, a verified original native event callback, or a full standalone client.

## Independently checked private candidate

The user-owned `decrypted files.zip` contains:
- `slinky2.decrypted/text.bin` SHA-256 `35165183210c4f50cde535dc98b806b29ed7efd8fb3da3822f416915559302af`.
- `slinky2.decrypted/data.bin` SHA-256 `8aee98d473f5092686ea3ed080828bbb02500e4bbd8d89130a3ce7751176dea5`.
- Reconstructed GUI/settings callback source `src/gen/mod_anti_debuff.cpp`: two original lowercase settings, `blindness` and `nausea`, backed by `data_2f3a70` and `data_2f3a90`.
- A native callback at candidate RVA `0x44940`: it checks the first byte as `== 1` before invoking the blindness-duration helper, and checks the second byte as `== 1` before two portal-distortion writes. The original source executable must not be redistributed.

The candidate event-18 callback slot is `0x48 + 18*0x10 = 0x168`. That static original-descriptor relationship does not establish that the isolated Forge test calls the original function.

## R439-to-R440 change

R439 split the first-party C++ `EventReplay` observer from the dedicated native `Anti Debuff` descriptor at recipient ID 1. The native `nativeClaimEvent18` JNI entry already returned the recipient ID; R439's Java code checked it, then discarded it and handed the native field bridge the old three-value `[generation, tick, event]` receipt.

R440 carries the **actual checked JNI recipient ID** across the last Java boundary. The R438-enabled `R435RunTickAgent.consumeEvent18ForWorld` now returns four values:
1. world generation
2. tick
3. event 18
4. native `EventReplay` Anti Debuff recipient ID (exactly 1 in the test fixture)

`NativeAntiDebuffFieldBridge.applyNativePhaseClaim` rejects missing or foreign recipient IDs before invoking any game-field writes. The R437 legacy path still returns three values and is not accepted by the new R438+ field admission path. The native one-shot claim, world-epoch checks, selected R390 owner policy and gameplay field port are unchanged.

The actual Minecraft single-player R416 handoff now checks the four-value receipt and tests both recipient tampering (`1 -> 0`) and a stripped three-value legacy token. Both must leave blindness/portal fields unchanged. The R438 Windows log verifier requires `R440_NATIVE_SUBSCRIBER_TAMPER_AND_LEGACY_DENIED_PASS`, ordered before the legacy replay and disabled-state rejection markers.

## Acceptance and remaining gaps

Re-run `.github/workflows/r438-native-owner-field-action.yml` at the final PR head together with the offline C++ core and Java8 workflows. Do not mark the change accepted until the exact-head checks pass.

**Still missing:** the original Slinky callback dispatch (not merely a first-party emulation), runtime synchronization between real GUI settings and the native descriptor, standalone vanilla JVM/agent lifecycle, and 66-module behavior parity. The Anti Debuff subscriber remains explicitly first-party test code; no original DLL or Java client is being shipped here.
