# R498 — owner-fenced first-party GUI mouse-candidate pairing

R492-R495 introduced a source-shaped first-party GuiScreen subclass and
an exact-screen, thread- and world-epoch-bound passive callback receipt.
However, it only counted mouse callback A/B invocations and discarded
coordinates and the button identity. It could not correlate a candidate
press with a matching candidate release and offered no bounded gesture
handoff to the already-existing native request/ACK architecture.

R498 changes the **dormant** generated subclass callback bridge.
After delegating to the original `axu` superclass, mouse candidate
A (`a(III)V`) and B (`b(III)V`) publish their three primitive
arguments to a bounded, first-party, same-thread receipt session:

- A records at most one held candidate with 0–7 button ID and
  nonnegative original GUI coordinates. Overlapping A events cancel
  the previous candidate; they never double-commit.
- B completes a candidate cycle only for a matching held button.
  A mismatch cancels it; B without A does nothing.
- `cancelHeld(owner)` explicitly aborts a pending candidate for a
  future original Minecraft focus-loss/ESC owner callback.
- World/player replacement or successor GuiScreen removal retires
  the entire session via R495. No subsequent release can resurrect it.
- Both the callback count and new candidate cycle count remain
  bounded by R492's 32-event limit; the bridge is not a native input hook.
- The diagnostic exposes only immutable copied event coordinates and
  counts, with **no** world, player, screen or JNI object references.

The new Java 8 `r498_java8_original_gui_mouse_candidate_cycle`
test covers unmatched B, A-only refusal, matching button/coordinates,
mismatch, overlapping candidate A events, explicit focus cancellation,
negative coordinates and world replacement. R493 now also requires
exactly one paired candidate in its four-callback dispatch proof.

**The distinction matters:** A/B are original class method
*signatures*, not yet a live physical press/release guarantee. R497
separately examines normal source CFG semantics. A matched candidate
cycle alone is NOT an authenticated native painted-menu hit or module
control request. No `GuiModuleControlHandoff` is called; the original
injected client input path remains unconnected and disabled.
