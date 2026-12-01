# R416 — one source-owned GL11 GUI request into the SAME native JNI session and a real isolated world

**Branch:** `integration/r395-gui-gameplay-staging`, draft PR #4.
**Verification status:** inspect the exact-head R416 workflow result; this document does not assert a pass.

## Why this step matters

R414 proved a painted Minecraft 1.8.9 GL11 GuiScreen -> real four-module JNI owner on the title screen, but closed the native owner before entering a world. R415 independently proved native Anti Debuff event-18 proposals -> actual Minecraft singleplayer potion and portal fields, but created its own native module selection. Neither proved a GUI request persisted into the SAME native owner that later performed a world action.

R416 adds a **separate, strictly opt-in, disposable CI-only** path. Existing R401 eight-toggle title-screen and R391 separate-world acceptance remain unchanged.

## Exact owner lifetime

1. The Minecraft-owned GL11 GuiScreen renders the original-style **Anti Debuff** native switch. Its source-owned paired mouse callbacks produce a single canonical request `id=1`; the JNI module manager acknowledges `requested=true, active=false, generation=0`.
2. Existing R411 focus-loss cancellation runs before the first request. The test restores the vanilla title screen and closes the GL11 UI session but **does not close the selected Java/JNI module manager**.
3. `R213NativeSprintBridge.retainedLocalWorldSession()` returns the **same Java `SprintObservationProbe` object**, gated to GitHub CI and a selected Anti Debuff module. It cannot manufacture a new owner or read title-only snapshots after world generation changes.
4. The test opens only a flat integrated-server singleplayer world under a new direct child of Java TEMP, with dummy account `R212GuiOffline` and no remote server.
5. The same native module manager consumes a first-party JNI source event-18 receipt and acknowledges a selected active generation-1 Anti Debuff policy. Its actual typed field action clears the live Minecraft player's blindness duration and both portal-distortion values.
6. Subsequent independent client ticks deliberately reject a replayed event receipt, a non-permitted field action, and a request after the native module is disabled. None may change the observed player fields.
7. JNI owner, native source receiver and Java field-action lease all close on the original client thread, followed by Minecraft shutdown.

## Important boundaries

- The JNI source event-18 receipt is a **first-party simulated dispatch**. It is not a recovered or authenticated original-Slinky event callback. The real Minecraft client/game fields and actual JNI/C++ module owner are exercised; the original game's private native dispatcher remains unverified.
- Scripted in-process `GuiScreen.mouseClicked`/`mouseReleased` execution is not a claim about a physically operated mouse.
- This is an isolated singleplayer CI test, not permission to inject, bypass anti-cheat, connect to multiplayer, modify system graphics, or ship a reconstructed production client.
- The other 65 original native-module registrations are not promoted to complete merely because one source-owned Anti Debuff path passes. The four GUI JNI controls and three offline policy models remain distinct.

## Reproducible tests

- `.github/workflows/r416-real-gui-same-native-singleplayer.yml` builds native JNI and GL11 from the exact integration checkout and runs the isolated Minecraft 1.8.9 Java 8 test with the SHA256-pinned, per-process R414 Mesa renderer.
- `tests/verify_r416_gui_to_world_anti_debuff.py --selftest` rejects malformed, missing, duplicated, reordered or overclaimed receipts.
- The real-game parser requires ordered records: title-screen GUI -> canceled stale click -> exactly one source-painted native GUI ACK -> retained selected owner -> real local world -> actual field mutation -> three negative actions -> clean shutdown, followed by Gradle success.
- Keep CI evidence with exact source SHA. Any failure is unresolved until its actual log is inspected, not silently counted as success.
