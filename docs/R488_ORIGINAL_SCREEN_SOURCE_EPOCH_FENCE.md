# R488 — original screen ownership vs. action-source world epoch

R486 admitted a first-party `axu` subclass only when the original
`ave` owner had a current world and player. Its `ownsScreen()` API
correctly answered whether the GUI still needed cleanup. That fact,
however, is insufficient authority for a future native module toggle:
Minecraft can replace the world or player while keeping a screen alive.

R488 adds two distinct, owner-thread-only questions:

- `ownsScreen()`: is the precise screen that this finite transaction
  opened still current? This can remain true after world loss, because
  cleanup of that screen may still be necessary.
- `actionSourceValid()`: is the original singleton, exact owned screen,
  same world object and same player object still present? Any loss of
  that original epoch refuses module input, regardless of UI visibility.

The screen port records the original world/player identities **before**
calling `ave.a(Laxu;)V` and rechecks them after the call. A different
world or player prevents a false successful-open result. Existing
`closeOwned()` remains allowed on the original owner thread even
after a world/player transition, provided this exact screen still
owns the vanilla GUI slot. Both successful retirement and supersession
drop held strong entity references; another vanilla screen is never
overwritten.

The existing disposable Java 8 test
`r486_java8_original_vanilla_screen_owner` now additionally checks
world swap, player swap, disconnect (world and player become null),
foreign-thread refusal and post-retirement action denial.

This is a lifecycle and provenance gate, not a physical input hook or
module activation. A real original-client input owner and native ACK
are still unimplemented. Verify exact-head CI before accepting the port.

## R1293 — exact source-owner post-close handoff review

The previously separate R504 GUI owner and R1271/R1292 native-module
controller still cannot both weave the original `ave.s()V` method.
The original Sprint action port requires the vanilla GUI slot to be
empty, whereas the GUI input receipt and its authenticated world/player
identities previously disappeared during ordinary screen retirement.

The existing `OriginalVanillaScreenOwnerPort` now has
`closeWithSameEpochReview()`. It invokes the same tested `closeOwned()`
cleanup and, **synchronously within the source-owner callback**, reviews
whether the original GUI slot became null while the exact game
singleton, world and player identities persisted across that close.
It returns a primitive boolean **only for this immediate close**:
no transferable token, persistent world/player reference, secondary
hook, action permission or future-tick replay exists.

The existing R504 mounted original-GUI callback uses this review for
both Escape closing and finite normal expiry, without changing its
native Sprint-request denial. A successful review is counted in the
diagnostic lifecycle summary. A world/player change, unrelated vanilla
successor GUI, no-op close, wrong-thread invocation or replay cannot
produce a positive post-close source review. Such cases still follow
the existing fail-closed cleanup/retry rules; specifically, closing a
stale GUI is not itself a failed cleanup.

Java 8 original-shaped regressions R486 and R506 exercise the same
source port and its actual mounted-callback path, including a positive
Escape → GUI-free continuity case, a world/player replacement, a
successor original GUI, no-op close retry and foreign-thread denial.
This is **not** a native game action, hardware mouse attestation, a
live original-client acceptance run or proof of original parity.
The remaining work is to consolidate the mutually exclusive game tick
instrumentation paths with owner-authorized action and JNI readback
only after authenticated input/provenance and explicit consent.
