# R447 — source-matched C++ ClickGUI Anti Debuff Effects -> real native owner

**Status:** implementation pushed to draft PR #5. Exact-commit compilation, Windows WGL execution and original standalone injected-runtime behavior **not verified**.

## Previous gap

The C++ reconstructed ClickGUI contained the recovered source widget metadata:

- `Anti Debuff / Effects / Blindness` — recovered Boolean
- `Anti Debuff / Effects / Nausea` — recovered Boolean

However, `MenuProfileBridge::toggle_recovered_boolean` still routes those particular widgets to local `MenuState` preview overrides. R443-R445 added an isolated Forge GUI and JNI route with native state, but it did not connect the user's actual C++ reconstructed ClickGUI widget hits and real native owner. R446 subsequently published the **four native + three offline** module identities to the combined C++ owner feed.

## R447 new C++ source-authority bridge

`include/slinkywinky/gui_anti_debuff_settings_handoff.hpp` introduces a value-only owner-published settings receipt and a separately authenticated GUI-to-module-owner request:

- `AntiDebuffGuiSettingsFeed` publishes ONLY on the module owner thread, using `SprintObservationPreview::anti_debuff_settings()` plus the current independently published native module state. It records source sequence, world generation, settings revision, `overridden`, Blindness and Nausea. It rejects mismatched native module selection/active state, duplicate revision, stale world, out-of-order sequence and foreign threads.
- `GuiAntiDebuffSettingsHandoff::request_painted_boolean_toggle` verifies that the **actual source widget index** belongs to `Anti Debuff / Effects`, the menu is expanded on the Visual tab, the widget is on the current recovered five-widget page, and the click is provided as an externally authenticated `RecoveredBooleanPreview` release from the same WGL native owner-painted frame.
- The GUI can queue only a value-only request with the exact settings revision and source epoch. It does NOT change preview configuration, mutate native game state, or mark its own ACK.
- `take_on_owner_if_current` rejects a queue whose source or settings publication changed before the module owner consumed it. A stale input cannot mutate current native flags.
- `apply_gui_anti_debuff_settings_on_owner` calls the **actual first-party `SprintObservationPreview::configure_anti_debuff`**, preserving the unmodified option, and confirms a fresh immutable native readback before publishing a higher settings revision and acknowledging the original GUI request.
- On a failed post-mutation publication or ACK, the settings feed is retired rather than exposing a stale value as a confirmed setting. This is intentionally a fail-closed prototype, not a fully transactional real-game mutation rollback.

## Actual Windows WGL paint and request path

`WglMenuOverlayHost::draw_with_native_anti_debuff_settings` renders the original recovered effect widgets using the exact same WGL frame and source epoch as the native module toggle, via `apply_all_native_owner_paint_receipts` and `apply_anti_debuff_settings_paint_receipt`.

`WglRetainedMenuPreview::draw_all_from_native_with_anti_debuff_settings` carries the authoritative effect values into **both the actual rendered GL11 frame and retained hit-test frame**. `queue_painted_anti_debuff_setting` accepts a separately authenticated paired source Boolean release, validates WGL context/viewport/thread and current retained painted frame, and queues the immutable request to the owner.

**This is an opt-in dedicated path**: ordinary `draw` and `pointer` remain preview-only, without inventing original game-input interception. The caller must explicitly supply the certified release and invoke the new owner-side apply. No Minecraft Java8 or injector callback is silently substituted.

## Regression coverage

The always-on `r446_four_native_gui_plus_three_offline_owner` CTest now also covers R447:

1. Three-to-four native source interface remains explicit and separate.
2. Actual Visual-tab recovered widget identities and render-session native paint receipts.
3. Independently queued Blindness and Nausea toggles, confirmed on the real first-party native C++ owner and reread into the settings feed. Local preview remains unchanged.
4. Bogus widget index, foreign catalog row, forged painted checkbox and wrong source sequence rejected without any native write.
5. Native settings toggled off and back on, preserving the other option on each edit.
6. Stale source publication after the GUI queues its request prevents any later settings mutation, with the healthy module feed retained.
7. Stale/foreign owner generations and native/offline module source disagreements fail closed in existing R446 integration checks.

## Still outstanding

- Verify C++ compilation and the executable CTest on both hosted platforms; verify the true GL11 drawing and hit receipt on Windows.
- Bind authenticated original Minecraft physical mouse events and the original source GUI widget handling into these new methods, instead of an externally supplied attested release.
- Connect the combined native owner and settings receipt to the **standalone injector and actual first-party JNI lifecycle**, then run full Minecraft 1.8.9 regression tests.
- Neither R447 nor R445 demonstrates the original Slinky closed-source callback at recovered RVA `0x44940`, nor 66 working gameplay modules. Keep PR #5 **draft** until evidence exists.
