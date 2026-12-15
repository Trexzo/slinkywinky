# R441 — GUI-owned Anti Debuff selection synchronizes a native event-18 subscriber

**Status:** implementation and regression coverage committed; Windows exact-head acceptance must pass before this is called verified. This is a first-party CI-only integration in an isolated Minecraft Forge 1.8.9 single-player process, not the original standalone Slinky injector or recovered commercial native code.

## Problem

The R439 first-party native `EventReplay` engine registered a distinct Anti Debuff descriptor for event 18, but initially enabled that descriptor unconditionally. R438/R440 required an independently enabled GUI/JNI owner before game-field writes, yet the phase engine itself had no authoritative GUI selection synchronization. Consequently its callback-list membership could drift from the GUI's requested state. R440 carried the correct native event-18 recipient identity into Java, but did not solve this registration state mismatch.

## Change

- `nativeSyncAntiDebuffEnabled(generation,tick,enabled)` operates on the C++ `PhaseOwner`. It validates native owner thread, matching live generation/tick, completed/idle world-update phase, monotonic one-use synchronization tick, and a valid Anti Debuff descriptor.
- A state transition uses the existing first-party `EventReplay.request` + `apply` queue, then confirms that event 18 has exactly one subscriber (the Anti Debuff descriptor) when enabled, and zero when disabled.
- The Minecraft Java 8 system-agent method `syncAntiDebuffSelection(minecraft, selected)` verifies the same Minecraft owner/game-world identity, forwards across Forge's secondary classloader, validates the four-word native acknowledgement and reports the result.
- R416 calls this method using the **acknowledged** R390 `SprintObservationProbe.ControlState.requestedEnabled`, rather than the painted GUI toggle bit. A duplicate synchronization at the same tick is refused.
- R438's native claim requires a prior acknowledged state synchronization, and refuses claims after the native subscriber is disabled.
- Event **phase** 18 is still dispatched when the subscriber is disabled, as in the original dispatcher model; the disabled module callback is not delivered. The native/Java receipt count adjusts to two generic callbacks instead of three, preserving ordinary world-tick continuity.
- The native selection lease is cleared at world retirement. No original DLL, decompiled executable or proprietary bytes enter this repository.

## Acceptance

The R438 real-game workflow verifies:
1. First GUI-selected native synchronization at generation 1, tick 1, with one active event-18 subscriber;
2. Duplicate sync refusal;
3. Native claim + real blindness/portal field action from the same world;
4. R440 foreign-recipient/legacy denial and R438 replay denial;
5. GUI/JNI disable synchronization at generation 1, tick 4 with zero event-18 subscribers;
6. Native claim refusal after disable without touching game fields;
7. World retirement and clean shutdown.

`tools/verify_r438_native_field_action.py` requires the sequence and exact owner-thread log origins. The R434 C++ regression covers event-18 phase completion with zero subscribers, enable/disable, and clean retirement.

## Remaining fidelity gaps

This is **post-event state synchronization in the isolated Forge harness**, not the original source callback's complete lifecycle. On the first tick of this test, the native test descriptor is already enabled before the GUI state is synchronized; the first real event-18 delivery is still first-party. The stronger next milestone is pre-world admission from the authoritative GUI owner, so **no callback can execute before owner selection**. The original source candidate callback at RVA `0x44940`, its two settings (`blindness` and `nausea`), original JVM/native injection, and complete module-manager parity remain unverified in a standalone Minecraft client.

Do not merge or publish a client as a complete Slinky reconstruction based on this first-party acceptance.
