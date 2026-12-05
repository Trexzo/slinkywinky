# R445 — independent Blindness/Nausea GUI settings control real Minecraft 1.8.9 fields

**Branch:** `reconstruction/r423-candidate-dispatch-static` (draft PR #5). **Status:** implemented and pushed; latest GitHub Actions and real-game verification pending. No original Slinky DLL loaded.

## Why this matters

The original decrypted Anti Debuff callback exposes two independently selected options, `blindness` and `nausea`. R443 moved both original option values into the retained same-JNI-owner title GUI state, and R444 verified the Nausea-OFF / Blindness-ON path on a fresh tick-3 native C++ event18 claim. R445 implements and asserts the exact complementary **Blindness-OFF / Nausea-ON** path on a new tick-4 native C++ event18 claim.

## R445 source integration

In the R438-gated, isolated Forge 1.8.9 single-player trial, `R212ForgeGuiInputProof.r416WorldTick()`:

1. Starts tick 4 with the native Anti Debuff module enabled and both options acknowledged ON by the retained R390 native owner.
2. Opens `R444WorldSettingsScreen` through Minecraft's own `displayGuiScreen` call. Its in-world `GuiScreen.keyTyped('b', Keyboard.KEY_B)` toggles `blindness` OFF through the exact native owner, leaving `nausea` ON. A stale key after screen closure is rejected and the unchanged JNI settings snapshot is checked.
3. Seeds an actual isolated Minecraft player with blindness potion duration 71 and portal distortion (0.8125, 0.1875).
4. Consumes the third distinct C++ event18 one-shot claim (generation 1, tick 4), via the system-classloader `R435RunTickAgent` and existing `NativeAntiDebuffFieldBridge`. Settings come from the retained native JNI owner, not a local Java test constant.
5. Requires `AntiDebuffFieldActions.Result` to acknowledge the event, report **no Blindness-duration write**, and report both portal-field writes. The potion duration remains 71 while `timeInPortal` and `prevTimeInPortal` are both exactly zero.
6. Reopens the same real in-world `GuiScreen`, reenables Blindness, confirms both JNI-backed original settings ON, and refuses another stale key after closing.
7. Only then deactivates the native Anti Debuff module, synchronizes zero C++ event18 subscribers and proves a disabled module cannot obtain another field-action claim. Native world retirement follows.

The old R416/R437 flows and the R418 in-world GUI module-toggle test are unchanged. The new path is only active under the existing R438 CI opt-in.

## Acceptance and negative controls

`tools/verify_r438_native_field_action.py` now requires:
- Three exact C++ / Java owner claim chains for native event18, ordered **tick 1, tick 3, tick 4**, with subscriber recipient ID 1.
- Both in-world complementary configurations, **Nausea OFF / Blindness ON** at tick 3 and **Blindness OFF / Nausea ON** at tick 4.
- Four post-close stale-key refusals (two after each pair of settings screens), with JNI state preserved.
- Correct Minecraft client-thread provenance for setting ACKs, field effects and native claims.
- The mutation/receipt evidence in the correct tick windows; all three claims preceding the final event18 unsubscribe and native retirement.
- Tampering negatives for wrong settings combinations, substituted/duplicate native claims, wrong tick IDs, incorrectly modified Blindness or portal fields, missing GUI ACKs and invalid event order.

The original C++ owner tests already independently cover all two-option combinations and invalid source events, but only the exact-head Windows real-game workflow can verify that the newly wired GUI and native claim path actually runs together.

## Boundaries

R445 uses first-party event18 delivery in an isolated CI-only Forge proof. `R444WorldSettingsScreen` is an intentionally small in-game test UI, **not** the complete recovered original ClickGUI. The candidate original Anti Debuff callback at RVA `0x44940` still has not been executed. Physical keyboard input, an original standalone C++ injection flow, GUI persistence, and full 66-module behavior parity remain unverified. Keep PR #5 as a draft until GitHub real-game and offline checks pass.
