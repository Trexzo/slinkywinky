# R452 — fixed R438 CI fixture and separated native-owner Effects authority from read-only WGL copies

**Location:** Draft PR #5, `reconstruction/r423-candidate-dispatch-static`. **Status:** implemented and pushed; fresh exact-head CI still required.

## Verified baseline before changes

Exact-head R451 commit `1c7465a0` completed 11 successful GitHub workflows. Windows JNI-enabled Release CTest passed **171/171**, including real WGL source widget paint and four consecutive real C++ native-owner settings toggles; standalone Windows Debug CTest passed **125/125**; Linux JNI smoke and Windows agent checks also passed. The one failing workflow was R438's **negative-control selftest**, while its separate real Forge 1.8.9 native-owner field-action job passed.

The R438 negative fixture previously emitted four `R444_CLOSED_WORLD_SETTINGS_GUI_KEY_REJECTED_PASS` entries using the `r416WorldTick` origin. The actual R438 validator (unchanged) requires the independently authenticated `R212ForgeGuiInputProof:r444WorldSettingsKey` owner. The R452 patch gives those four **synthetic fixture lines** their correct game-owner origin, preserving all of the validator's marker counts, owner checks, ordering constraints and 50+ forged input negative cases. No original-game runtime actions are changed by this patch.

## Security boundary closed

R447 and R451 both painted identical `MenuNativeAntiDebuffSettingsPaint` frames, but with different authorization:

- **R447 native-authoritative paint:** the same C++ `SprintObservationPreview` owner independently publishes canonical module state and Anti Debuff settings. A certified original widget mouse release can propose a settings edit; native owner revalidates and ACKs.
- **R451 Java8 world-copy paint:** the separate Forge WGL renderer receives a **copy-only** atomic Java JNI snapshot from a different DLL. It can paint exact native-looking Blindness/Nausea values, but cannot independently authorize owner mutation.

R452 adds the explicit `MenuAntiDebuffPaintOrigin` enum (`Unverified`, `NativeOwner`, `WorldReadOnlyCopy`) to each immutable painted settings receipt. The native source-paint method stamps `NativeOwner`, the world-copy painter stamps `WorldReadOnlyCopy`, and the default is fail-closed `Unverified`. The real C++ `GuiAntiDebuffSettingsHandoff` now requires `NativeOwner` *in addition* to all the existing exact epoch, revision, owner-thread, widget, active tab, sibling value and painted source proof.

The input gesture frame-equality check includes this new provenance, so a held pointer cannot silently change from native authority to read-only world copy even when every on-screen value remains identical.

## Regression tests

- The Windows WGL test `r448_real_wgl_anti_debuff_effects_paired_native_ack` now constructs a **four-module read-only copy** whose source sequence, generation, settings revision, both values and exact recovered widget all match the genuine separately published seven-module C++ native owner. It then attempts to call the real native-owner settings handoff and requires **rejection solely because the frame is a world copy**, leaving C++ state unchanged.
- `native_menu_mouse_gesture_safety` checks that an otherwise identical repaint changing only the authority enum revokes a held click, in all three GUI panel modes.
- Cross-platform `r451_world_effects_readonly_source_paint` verifies that the painted source receipt always carries `WorldReadOnlyCopy`.

These regression assertions must pass on the new exact commit. The tests do **not** make the copied Java JNI renderer a native settings owner or establish a real standalone original client hook.

## Next major gap

The original in-world Minecraft 1.8.9 input callback still authorizes only the four-module source-toggle path in the Forge acceptance environment. An actual source-identified Blindness/Nausea click must be paired with the **same Java8 native owner** and then independently ACKed, without using the read-only world-copy receipt as a permission. Implement that protocol only after validation confirms no source-owner privilege confusion; do not merge PR #5 or claim original standalone runtime parity until the production Java8 lifecycle/injector is verified.
