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
