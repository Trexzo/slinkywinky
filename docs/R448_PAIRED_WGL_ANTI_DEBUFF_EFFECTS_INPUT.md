# R448 — paired Windows WGL Effects release reaches native owner, not preview

**Status:** Source implementation and regression tests committed to draft PR #5. Exact-commit build, real WGL test execution, original Minecraft injection and 66-module fidelity are not yet verified.

## Defect uncovered in R447

R447 implemented a native-authoritative source-widget state feed and a `queue_painted_anti_debuff_setting` method. But the older `WglRetainedMenuPreview::pointer` processed the same `RecoveredBooleanPreview` mouse-up through `MenuProfileBridge::toggle_recovered_boolean`, **editing only the local preview**, and then unconditionally discarded `last_drawn_frame_`. An ordinary mouse-up therefore did not reach the native settings owner. A subsequent call to the R447 queue method would be rejected because the authenticated painted frame had already been retired. Claiming the actual GUI click path was wired would have been incorrect.

## Fix

- Every native-authoritative Anti Debuff settings paint now stamps `MenuRenderFrame::native_anti_debuff_settings_paint` with the exact source sequence, world generation, settings revision and both original Effects values. Preview-only frames have no receipt.
- `GuiAntiDebuffSettingsHandoff::request_painted_boolean_toggle` refuses a handoff unless the exact painted settings receipt matches the independently published source and native settings feed. A matching module toggle receipt is still required.
- The legacy `WglRetainedMenuPreview::pointer` API and its behavior for unrelated preview controls remain unchanged. When called on a source-certified Anti Debuff Effects widget, it now **refuses the local-preview write** instead of silently consuming an authoritative click as a preview change.
- New opt-in `pointer_with_native_anti_debuff_settings` follows exactly the same `MenuMouseGesture` down/move/up source geometry, owner thread, WGL context, viewport, foreground and exclusive dispatch preconditions. On a certified Effects mouse-up, it calls the settings handoff **while the existing painted frame is still alive**. The preexisting release-scope invalidation then retires that frame and prevents replay.
- Native owner applies only the requested Effects option; the other option is checked during both source validation and independent handoff acknowledgement. Settings acknowledgement requires exactly one new revision and permits subsequent settings clicks on the **same retained GUI channel** with monotonically increasing IDs.
- An attempted foreign owner ACK cannot retire a valid handoff. No new Minecraft game-field writes are added.

## Regression tests

The new Windows CTest `r448_real_wgl_anti_debuff_effects_paired_native_ack` creates a disposable private Win32/WGL context and renders the real first-party retained GL11 menu. It tests original recovered source-widget hit geometry for Blindness and Nausea, and then:

1. Ordinary preview-only `pointer` refuses an authoritative Effects release, with native state unchanged.
2. Opted-in native `pointer_with_native_anti_debuff_settings` accepts four paired, source-identified clicks (Blindness OFF, Nausea OFF, Blindness ON, Nausea ON), all on **one reusable GUI handoff**.
3. Every click yields a pending request **before** frame retirement; native owner applies it, publishes a fresh revision and acknowledges it.
4. An unrelated thread cannot ACK a pending request.
5. The same source-painted menu renders the updated values, with the original other option unmodified on every edit.
6. Advancing the module source sequence **during a held press** denies the release before any owner mutation. Re-publication at the new sequence restores normal drawing.
7. Advancing the native settings revision **during a held press** likewise denies the release. A newer source-authenticated paint restores drawing.

The all-platform R446/R447 integration test still covers cross-thread native owner and settings delivery independent of GL11, mismatched source ids, and world-epoch admission.

## Deliberate limitations

This test provides the first **real retained Windows WGL paired mouse-release-to-native-owner path** for the two Effects options, but it does not install an original Minecraft mouse hook, use the original closed-source Slinky DLL callback, or wire the verified Java8 classloader/injector to this persistent C++ owner. `exclusive_dispatch_attested` and `foreground_verified` must be supplied by a separately authenticated input owner; they are not automatically true.

Do not merge PR #5 or claim full original-client parity on the basis of source review alone. Acceptance requires exact-head GitHub Actions (Windows WGL, Linux C++ core, Java8 and relevant Forge integration) and later a real Minecraft 1.8.9 runtime test.
