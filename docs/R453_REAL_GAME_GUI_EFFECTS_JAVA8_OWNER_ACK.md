# R453 — opt-in Forge 1.8.9 WGL Effects source click to same Java8 JNI owner

**Branch:** `reconstruction/r423-candidate-dispatch-static` in draft PR #5. **Status:** implemented and pushed; latest head CI is not yet verified.

## Security / source architecture

R450 returned an atomic snapshot of four native module owners and both original Anti Debuff Effects settings. R451 copied this owner-coherent state into an **independent read-only** real WGL renderer in the experimental Forge 1.8.9 in-world GuiScreen. R452 made the privilege distinction explicit: `WorldReadOnlyCopy` paint is not `NativeOwner` and cannot call the R447 C++ owner settings handoff.

R453 deliberately **preserves** that separation. The isolated `slinkywinky_r405_four_gui_overlay` DLL continues to have NO `SprintObservationPreview` owner pointer and does not change module settings. It supplies **only** a paired input-source candidate from the actual WGL frame:

- `nativeWorldEffectMouseDown(width,height,x,y,ms)` is admitted solely on a source-stamped, expanded, visible Anti Debuff → Effects Boolean widget painted with `MenuAntiDebuffPaintOrigin::WorldReadOnlyCopy`.
- `nativeWorldEffectMouseUp` rechecks the exact WGL graphics owner, source sequence, world generation, same original widget, settings revision and both sibling values; the shared `MenuMouseGesture` enforces identical source frame and the 1500 ms physical hold limit.
- Its seven-long immutable return value is `[sourceSequence,worldGeneration,settingsRevision,optionIndex,priorBlindness,priorNausea,desiredValue]`. This is a **request candidate**, never an ACK.
- The separate, same-thread Java8 `R419WorldNativeGl11` validates the candidate against the *current* R450 `SprintObservationProbe.expandedOwnerEffectsSnapshot()`, the source receipt and its private unconsumed request identity. A copied WGL frame alone cannot write game settings. Only an independently authenticated original `R418WorldControlScreen` Minecraft game-thread callback may call `acknowledgeEffectSourceRequest`.
- `R213NativeSprintBridge` independently returns the identical persistent `SprintObservationProbe` owner and acknowledges exactly one option change while preserving the sibling. Java reads back the owner and the next actual `drawScreen` publishes a new immutable Effects source revision to WGL. Replays are refused because the pending request is consumed **before** mutation.
- Source test helpers can locate test checkbox pixels, but their output is neither an OS event nor an input/ACK capability. A real Minecraft callback still provides paired input edges. Real pointer coordinates have not yet been certified against all non-1:1 Minecraft GUI scale modes.

All R453 behavior is gated by **`GITHUB_ACTIONS=true`**, R416/R418/R419/R420 owner/source admissions, and `SLINKYWINKY_R453_EFFECTS_WORLD_MOUSE_TEST=1`. Production standalone original injection paths remain unchanged.

## Tests

- The Windows C++/JVM/WGL C ABI regression `r406_real_wgl_four_module_jni_roundtrip` now tests both original Effects source widget hits, orphan mouse release, off-target down, mixed-checkbox down/up mismatch, source-consistent redraw mid-hold, stale revision refusal, and >1500 ms held-click rejection. It asserts no C++ owner field mutation.
- The real 1.8.9 `R418WorldControlScreen` fixture (the actual `GuiScreen.mouseClicked/mouseReleased` Java callback methods, **scriptedly invoked**, not a physical mouse) performs four option clicks per world screen: Blindness OFF/ON and Nausea OFF/ON. It checks native owner readback after all callbacks and that both settings return to their initial values.
- `tests/verify_r453_world_effects_source_click.py` requires exactly eight individually identified source/owner option ACKs across two separate in-world GuiScreen sessions, before the existing R420 module toggle ACKs, plus two source settings roundtrip receipts. The selftest forges missing, duplicated, reordered, wrong-source, wrong-generation, wrong-option and privilege-elevation evidence.
- `.github/workflows/r453-real-in-world-native-effects-click.yml` defines a dedicated CI-only real Forge run; to avoid dependence on PR-added workflow discovery, the existing `.github/workflows/r438-native-owner-field-action.yml` also registers separate `r453-negative-controls` and `real-windows-forge-189-in-world-effects-click` jobs on this branch.

## Acceptance and caveats

**R452 is a verified baseline:** the R451 Windows JNI-enabled CTest completed **171/171 passed**, including native-owner anti-debuff paired WGL tests, while Windows Debug completed 125/125 and R452's original GitHub workflows subsequently completed except a cancelled agent job.

**R453 is NOT yet verified** at document authoring time. Its new code must build and its exact-head Windows JNI + Forge test jobs must PASS before any claim of runtime acceptance. A Forge scripted mouse callback is not the original standalone Slinky DLL injector, original in-game WGL event hook, production lifecycle, or full reconstructed module parity.

Next milestone: certify the R453 exact-head CI results and test original Minecraft GUI scale coordinate mapping and pointer ownership under real physical events before integrating the effect controls with the standalone Java8 agent.
