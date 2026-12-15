# R449 — source-settings receipt and preview/native input-mode fence

**Repository:** Trexzo/slinkywinky, draft reconstruction PR #5. **Status:** implemented in source; exact-head GitHub Actions, compiler and actual Minecraft validation pending.

## Why R448 needed this correction

R448 wired first-party Windows WGL paired mouse-down/up to a native-acknowledged Anti Debuff Effects settings request. The older shared `MenuMouseGesture::equivalent_frame()` compared source module paint and preview controls, but did **not** compare `MenuRenderFrame::native_anti_debuff_settings_paint`. Its frame-consistency gate could therefore admit a held pointer after an intervening render changed the native settings revision or other option, even though a later independent owner request might reject it.

The other gap was an input-mode transfer: the legacy preview-only `pointer` and the new `pointer_with_native_anti_debuff_settings` both used the same retained `MenuMouseGesture`. Without pinning the input mode at mouse-down, a Down admitted by one API could be released by the other API. Native source and settings revalidation was performed during dispatch, but the paired physical-input channel itself lacked an explicit mode fence.

## Changes

- Added equality and inequality for `MenuNativeAntiDebuffSettingsPaint` using exact source sequence, world generation, settings revision, Blindness and Nausea bits.
- `MenuMouseGesture::equivalent_frame()` now compares the optional native Effects receipt, in addition to the preexisting native module paint, local UI values, geometry and visual motion.
- `WglRetainedMenuPreview` records **preview-only versus native-authoritative** mode after a successful physical Down. Every Move/Up must use the same mode; an attempt to cross modes cancels held input and revokes painted geometry **before any settings or preview mutation**.
- Input mode is cleared on cancellation, explicit navigation, focus/viewport invalidation, synthetic release drain and session close. A new Down starts from a clean mode.
- Legacy preview-only methods and all unrelated module controls preserve their existing API and behavior. R449 does not install an original Minecraft mouse hook.

## Regression tests

The existing always-on cross-platform CTest `native_menu_mouse_gesture_safety` tests all three menu panel modes and checks unchanged-native-receipt acceptance versus release refusal after settings revision, sibling value, world generation and receipt-removal drift.

The Windows-owned WGL integration CTest `r448_real_wgl_anti_debuff_effects_paired_native_ack` now additionally proves that both cross-mode physical-input transitions fail:
- Native-settings Down -> preview-only Up: no pending native request, no local preview edit, frame revoked.
- Preview-only Down -> native-settings Up: no pending native request, no local preview edit, frame revoked.

The existing R448 suite still checks valid paired setting toggles, acknowledged native settings, the unchanged sibling option, stale source publication during a held click, stale settings revision during a held click and successful authoritative repaint recovery.

## Limits and next step

No exact-head workflow result is known at commit time, so do not mark the new tests as passed just because their assertions were added. The original source candidate widget catalog marks `example_enabled` as a **presentation example**, not a verified original-client settings default. Do **not** seed unknown runtime defaults from those values. An independent native owner settings publication remains mandatory before enabling authoritative GUI controls.

The larger reconstruction gap is connecting the first-party C++ WGL menu and native module owner to authenticated original Java8/Minecraft render and input ownership, then validating on an actual standalone injected instance. The existing R405 JNI proof remains a disposable Forge test, not the finished standalone injection architecture. Keep PR #5 draft until reproducible runtime evidence and CI pass.
