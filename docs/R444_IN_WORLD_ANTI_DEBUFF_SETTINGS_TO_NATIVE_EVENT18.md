# R444 — same-owner in-world Nausea setting controls real Minecraft fields

**Status:** implementation and acceptance-negative controls pushed; exact-head CI pending. This is a first-party isolated Minecraft Forge 1.8.9 test, not the original standalone Slinky injector or recovered commercial native callback.

## Why this matters

R443 proved that original candidate Anti Debuff settings (`blindness` and `nausea`) could be entered through a title-screen Minecraft `GuiScreen.keyTyped` test and read back from the retained native JNI owner. It did **not** prove that changing the settings while a world was already active affected the next real field action. The original source candidate callback at RVA `0x44940` remains unexecuted.

R444 extends the existing R438 real-C++ native event18 acceptance path without changing the legacy R416/R437 flows or event-phase scheduling.

## Code path and assertions

1. On the third real `Minecraft.runTick -> WorldClient.updateEntities` callback, the existing owner first refuses an unpermitted event18 action. This refusal does not consume the native claim.
2. On Minecraft's client thread, a disposable, genuinely Minecraft-owned in-world `R444WorldSettingsScreen` is displayed. The CI fixture sends an `N` keyboard callback through `GuiScreen.keyTyped`, which reads the retained native settings snapshot and changes only the `nausea` field via the same `R213NativeSprintBridge` / `SprintObservationProbe` JNI session.
3. Before any new native action, the UI closes and a stale key is explicitly refused without altering native settings.
4. The local isolated player's blindness and portal fields are re-seeded. A **new native C++ event18 claim** for generation 1, tick 3 is consumed through `R435RunTickAgent` and `NativeAntiDebuffFieldBridge`; the original two native-owner settings are read back on the owner thread.
5. The accepted action must set the blindness potion duration to zero, **without writing or clearing either portal-distortion field** while `nausea=false`.
6. The same in-world settings GUI reenables Nausea, validates its native acknowledgment and refuses a stale key after closing; event handling then continues normally.
7. Tick 4 disables Anti Debuff and suppresses further field-action claims; native retirement and client shutdown follow.

The R438 log verifier now demands **two separate native C++ event18 claims** (tick 1 and tick 3), each with matching subscriber recipient ID 1 and matching Java-side claim timestamps. Both a complete original settings configuration and a later Nausea-OFF profile are checked. The verifier locates replay evidence in tick 2, the in-world settings action in tick 3, and disabling in tick 4; it rejects mismatched callback provenance, tampered flags, replayed ticks, post-close setting requests and post-retirement state mutations. Its fixture now inserts proof records at their corresponding Minecraft tick boundaries, not at shutdown.

## Limitations

- Source-backed setting names and their effects are grounded in the user-owned decrypted reference, but this test uses a **first-party** JNI controller and scripted in-process `GuiScreen` key calls, not physical OS keyboard input or original Slinky ClickGUI controls.
- The second native event18 claim derives from the first-party `EventReplay` dispatcher, not the original candidate's binary callback function.
- Native GUI owner settings are not automatically persisted across standalone client restarts or wired to original profile saving.
- This strengthens one module's isolated behavioral integration; it does not demonstrate all 66 modules, original-runtime injection, full ClickGUI parity or a standalone release.

Do not merge PR #5 or call R444 accepted until the exact-head Windows real-game and offline regression workflows have passed.
