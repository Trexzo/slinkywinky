# R443 — Blindness/Nausea settings retained from Minecraft GUI to native event-18 field admission

**Scope:** first-party isolated Minecraft 1.8.9 single-player Forge acceptance. This is not a standalone Slinky release, original native callback implementation, or proof of the complete original menu.

## Problem

The archived candidate Anti Debuff callback (RVA `0x44940`) refers to two original settings, `blindness` and `nausea`. R389 already placed both values in a session-owned native C++ `SprintObservationPreview`, but R416's real-world test still configured both with an unconditional `setAntiDebuffSettings(true,true)` **after** entering the world. The native GUI-selected module state and its settings did not share the same tested title-screen input path, and the R438 field bridge trusted the Java caller's setting flags when admitting the native claim.

## R443 change

- The retained native owner exposes an immutable, versioned five-word settings snapshot: `[contract=1, overridden, blindness, nausea, worldGeneration]`. The getter requires the original thread/session and fails after retirement. The JNI and Java 8 representations validate the shape and flags.
- The R213 GUI adapter provides a read-only settings snapshot and verifies every settings write against that same native owner, not a local GUI boolean.
- In the **test-only** R401 title-screen GuiScreen, `B` toggles `blindness` and `N` toggles `nausea` using Minecraft's own `keyTyped` callback. The scripted CI fixture drives those actual callback methods and confirms the two native ACKs. Those keys are *not* asserted to match original Slinky's keybindings or ClickGUI layout.
- R416 obtains the original two settings from this native title-screen session at the first world tick and never calls the old hardcoded in-world setter. Both native and Java source tests verify default-off state, independent options, generation transitions, foreign owner refusal, and shutdown.
- The R438 `NativeAntiDebuffFieldBridge.applyNativePhaseClaim` checks the native settings snapshot and requires the input settings observation to agree **before** invoking the C++ one-use event-18 claim. The actual field-action context is constructed from the same native snapshot. A deliberately falsified blindness flag must be rejected without consuming a claim or modifying the Minecraft fields.
- Previous synthetic/legacy receipt pathways remain for their independent regression tests; R443 adds no gameplay network, packet or remote-server hook.

## Acceptance

- `reference_compat/tests/test_r388_anti_debuff_owner.cpp`: owner settings snapshots, world transitions, foreign reads and shutdown.
- `tests/java/dev/slinkywinky/SprintObservationProbeSmoke.java` and `tests/run_r204_sprint_observation_jni.cmake`: Java8 native settings ABI and cross-language readback.
- `.github/workflows/r438-native-owner-field-action.yml`: real isolated Minecraft acceptance requiring `R443_TITLE_GUI_NATIVE_SETTINGS_PASS`, `R443_REAL_WORLD_NATIVE_GUI_SETTINGS_RETAINED_PASS`, and `R443_FORGED_ANTI_DEBUFF_SETTINGS_DENIED_PASS`, along with earlier R438–R442 controls.

**Verification caveat:** the exact PR-head GitHub workflows must pass before these new contracts can be called accepted. The remote authorized Windows machine is offline; CI cannot be replaced by an asserted local runtime result.

## Still incomplete

The actual original Slinky callback at RVA `0x44940` is *not* executed in the test. The title-screen B/N keys are first-party testing controls, not validated original GUI layout. Source-accurate profile serialization, arbitrary in-world setting changes, complete Java 8 standalone injection and the other original 65 module behavior integrations remain unfinished. The configuration readback is a stronger owner boundary but does not by itself establish full original-client fidelity.
