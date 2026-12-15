# R446 — seven-source-row C++ GUI adapter (four native / three offline)

**Draft branch:** `reconstruction/r423-candidate-dispatch-static` in PR #5.

## Resolved integration gap

The R267 `CombinedModuleOwnerAdapter` was tied to the older R211 three-state native owner snapshot. The independently recovered R389/R390 Anti Debuff native owner state was consequently usable in a Forge-only JNI acceptance scenario and in a standalone C++ `GuiModuleControlHandoff` *fixture*, but could not be dispatched by the existing combined C++ GUI/ArrayList owner path.

R446 adds an explicitly selected four-native source mode **without altering or reinterpretating the legacy R211 three-state interface**.

## Implementation

- `publish_on_owner` and `apply_request_on_owner` preserve the legacy R267 model (No Jump Delay, No Slow, Sprint + No Hit Delay, Safe Walk, Fast Place).
- New `publish_expanded_on_owner` and `apply_expanded_request_on_owner` use the actual `SprintObservationPreview::expanded_control_states()` method. The fourth owner `Anti Debuff` is published with its real requested/active/world-generation fields. The three offline policy owners retain independent status/provenance.
- Snapshot ordering and counts are checked against **separate compile-time three- and four-name lists**. All provider generations, current source sequences, world readiness, and every row's identity are checked. The expanded source contains exactly seven reported rows.
- The GUI-to-native mutation path now calls `GuiModuleControlHandoff::take_on_module_owner_if_current(feed)`, not the legacy unchecked dequeue. A stale queued GUI request is rejected before touching the native owner, leaving a newer valid feed intact.
- A successful request must acknowledge a newer source-sequenced snapshot from the same world generation and must change only the requested module. No preview flag is accepted as native authority.
- On first successful publication, the adapter pins its **legacy-three versus expanded-four ABI mode**. Attempting to switch the mode on the same instance is refused without invalidating the valid source publication. Genuinely inconsistent native/offline generations still quarantine the feed.
- This is a C++ same-owner adapter, not itself a claim of original DLL callsite or Java/JNI integration.

## New integration test

`tests/test_r446_expanded_gui_native_owner.cpp` uses:
1. A distinct actual C++ `MenuState`, `MenuProfileBridge` and `MenuNavigation` on a GUI thread to request the original Visual-tab `Anti Debuff` toggle via `GuiModuleControlHandoff`.
2. The real first-party `SprintObservationPreview` owner + `RecoveredSourcePolicyOwner` on the module thread to apply the request and publish the acknowledged state.
3. Runtime roster verification of four native-owner rows, three offline-only rows, and all 66 registered descriptor identities.
4. Native Anti Debuff field **policy proposals** under explicitly admitted synthetic source event 18, plus an actual owner disable preventing further proposals.
5. The same combined channel for No Slow and Safe Walk, proving the fourth control did not make older controls or offline policy owners disappear.
6. World loss, preserved requested-but-inactive selections, next-generation reentry with preserved independent Nausea settings, foreign owner refusal, and inter-provider epoch mismatch quarantine.
7. Explicit refusal to send a legacy three-state publication through an already admitted four-state source channel, while leaving its valid seven-row feed unchanged.

Added as the always-on cross-platform CTest `r446_four_native_gui_plus_three_offline_owner` in the repository root `CMakeLists.txt`, not dependent on the external PR2 checkout.

## What is and is not established

This connects the C++ *source GUI state/owner boundary* to the fourth native module owner in the same architecture used by the other native modules. It is not yet a full actual `Windows WGL -> JNI -> original Slinky` runtime integration; the C++ test only uses the first-party reconstructed owner, not the original DLL injection path. Original Anti Debuff source settings are still separate from this module-enablement bridge; they are exercised by the R443-R445 Forge acceptance path.

**Acceptance:** until the exact-head C++ core and Windows workflows complete successfully, this implementation remains unverified. Do not merge or publish it solely on the basis of the test code.
