# R411 — four-module GUI source-focus cancellation

**Integration branch:** `integration/r395-gui-gameplay-staging` / draft PR #4. This is an isolated Minecraft Forge 1.8.9 title-screen experiment, **not** a production standalone injected client.

## Problem

The original four-module R405 GL11 JNI interaction retained the source-owned Down/Up pair, but did not cancel it on loss of the application window's foreground status. Unlike the older Sprint-only R215 path, a held Java `sourceHeld` flag could outlive a foreground change. A later Up could then be forwarded to the native menu without a current foreground admission.

The correct boundary is a paired mouse gesture owned by *both* Java's real Minecraft GuiScreen and the first-party C++ JNI menu, invalidated together when focus is lost. No GUI preview state can substitute for a native owner acknowledgement.

## Changes

- Added `R401FourNativeScreen.observeSourceForeground(boolean)`: on inactive status, cancels the real JNI menu's held gesture, drops Java's held flag and quarantines input until foreground is observed again.
- Interactive, non-fixture GUI paths sample `Display.isActive()` on paint and mouse edges. Scripted CI uses a **labeled synthetic focus transition** instead of pretending its runner changed actual OS focus.
- Source-origin mouse Down refuses inactive status. Up on inactive status revokes any held pair. An orphan Up after refocus cannot create a request.
- In the actual Forge GUI fixture, the first module's painted Down is deliberately held, focus is revoked, then inactive Down and two stale Up cases are exercised. Assert no request ID, no JNI owner acknowledgement, and no requested-mask or source-sequence change before the real first click.
- The strict R409 parser now requires a single R411 cancellation proof **before** all eight real JNI owner acknowledgements and rejects altered, missing, or reordered markers.

## Acceptance

1. Python receipt validator `tests/verify_r409_real_forge_four_gl11.py --selftest` rejects all negative fixtures.
2. On the exact commit, Windows GitHub CI builds Java 8 JNI and the isolated WGL native GL11 library.
3. Real Forge 1.8.9 title-screen test emits `R411_SOURCE_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS` once before the eight R405 native-source owner receipts.
4. Existing four-name ON/OFF source sequence remains eight valid acknowledgements and restores the original GuiScreen, with no in-world writes.
5. Native and loader checks remain unchanged; do not infer full original Slinky, production injector, mouse hardware focus transitions, or all 66 functional modules.

**Actual end-to-end CI must be checked separately**. This document does not assert completion until the exact head's real-game check succeeds.
