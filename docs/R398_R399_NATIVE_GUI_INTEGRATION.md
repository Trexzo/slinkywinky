# R398–R399: preserving the original native ABI while making four switches source-authoritative

**Branch:** `integration/r395-gui-gameplay-staging` / draft PR #4.
**Safety:** opt-in source-fixture rendering only. No injector activation, Minecraft input interception or gameplay write is implied. PR #1 and PR #2 stay unmerged.

## R398: root-cause repair of nine merged CI failures

The R397 GUI capability expansion grew `kNativeOwnerProbeNames` from three to four. The legacy `NativeModuleSnapshotAdapter::copy_state` continued requiring `native.control_states().size()==3` but iterated over that expanded four-name array, reading `(*original)[3]` out of bounds. This caused the shared R246 test to abort and made R247–R253 real native recovery tests fail on Linux and Windows.

The fix makes source compatibility explicit:
- `kLegacyThreeOwnerNames`: immutable original R211/R246 `[No Jump Delay, No Slow, Sprint]` source-state wire contract.
- `kNativeOwnerProbeNames`: four canonical JNI-backed GUI controls, adding `Anti Debuff`.
- `NativeModuleSnapshotAdapter` now validates `original->size()==kLegacyThreeOwnerNames.size()`, statically asserts exactly three, iterates only three rows and reserves the actual expected count.
- `test_r263_module_control_capabilities` checks both arrays' order and counts.

An expanded GUI capability is not permission to change an existing binary source-state ABI.

## R399: real native-state-driven GL11 switch state

The original GL11 switch renderer only uses a local profile-setting flag for eight legacy modules; No Jump Delay, No Slow, Anti Debuff are outside those eight. Simply changing their `MenuItem.preview_enabled` value would **not** make them visibly ON, and would incorrectly conflate preview settings with native owner confirmations.

The new design separates those concerns:

1. `MenuNativeOwnerPaint` stores a copied, bounded render-only receipt: catalog index, source sequence, world generation, and requested bit. Ordinary `MenuRenderSession` frames have **no** receipts.
2. `apply_native_owner_paint_receipt` reads `ModuleArrayListFeed::latest()`, enforces the exact expected source sequence, authenticated canonical name, source tab, source row and consistent generation. It refuses unknown/preview-only modules, duplicate rows and mixed source generations.
3. `WglMenuOverlayHost::draw` has a new overload that obtains a source frame and decorates it before the same actual GL11 renderer draws the switch. `WglRetainedMenuPreview::draw_from_native_feed` additionally stamps the last *successful* original-source hit-test snapshot with that exact receipt.
4. GL11 uses `native_owner_paint` for the switch's requested color/knob, **without** changing `MenuState.preview_enabled`, profile state or gameplay.
5. Native `hit_test_menu` admits a non-profile-backed canonical switch only if the immutable painted input frame contains its matching native receipt. Normal preview-only frames retain the old permission boundary.
6. `MenuMouseGesture::equivalent_frame` includes the receipt; a changed native selection, sequence or world generation cancels a held click. A mismatched or stale gesture is not replayed.
7. The existing R214 isolated Forge JNI GL11 Sprint path is routed through `draw_from_native_feed` after the pinned startup navigation, preserving its legacy rendered switch receipt test.
8. The new `r399_four_native_switch_source_paint_receipt` CTest walks all four canonical source rows, checks true/false GL11 prepaint receipts, actual source hit-test geometry, paired source-shaped mouse events, handoff to an independent module-owner thread, published source-sequenced acknowledgement, stale click rejection and unchanged local preview.

### Important limitations

- R399 validates the C++ rendering and source-owned mouse/handoff boundary, **not** independently obtained physical hardware clicks in a live Minecraft client for all four modules.
- The existing Forge R214 GL11 fixture is still Sprint-focused; generalized module selection and real four-switch in-game GL11 mouse playback require further integration.
- R391 Anti Debuff Forge trial still simulated its source-event-18 phase; it is not proof of original commercial Slinky dispatcher parity.
- The remaining 59 native-registered GUI names are still preview-only in R397's capability contract, not live modules.

## Acceptance and regression criteria

- `r246_native_three_module_owner_snapshot_and_gui_ack` and R247–R253 source-owner recovery must pass after R398 on Windows and Linux.
- `r263_module_control_capabilities_67_66` must assert exactly three legacy wire states and four GUI probes.
- `r399_four_native_switch_source_paint_receipt` must pass all four state paint and source-shaped mouse/owner ACK checks.
- Windows real GL11 R214, R216 and R217 fixture must preserve visual receipts and one-pass behavior, with no GUI preview mutation.
- Java8 original loader and independent mouse-queue expiry checks must continue passing after R396.

Tests are **not** declared passed in this document until the exact tip commit has successful corresponding CI evidence. Draft integration remains unmerged until the applicable gates are verified.
