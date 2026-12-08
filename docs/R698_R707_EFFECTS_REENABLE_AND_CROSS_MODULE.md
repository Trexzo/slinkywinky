# R698–R707 — source-tick replay fencing and independent field ownership

This is one GitHub-only, combined batch on draft PR #5. It does **not**
install anything locally or claim the original commercial game's parity.

## Correct R697 source mutation test

The R697 JNI/C++ executable job passed, but one Python mutation replaced the
`partialPortalWrite()` method declaration rather than the call executed by
`main()`. The source audit now requires the indented real call site. The
mutation test replaces that same exact line, preventing a false pass.

## Source and native lifecycles

- **R699:** the fifth Anti Debuff field owner now retains an accepted-tick
  high-watermark and native world-generation fence across `release()`.
  F7 disable / reenable can use only *new* observations. A different world
  requires a fresh owner.
- **R700:** Java 8 source tests exercise 128 same-world reenable cycles,
  duplicate/older source ticks, new world epochs, no-op tick consumption,
  and post-write world/player identity drift quarantine.
- **R701:** JNI integration exercises actual C++ Anti Debuff decisions
  around an independently acknowledged module OFF/ON. An older JNI source
  is refused while the fresh decision writes the Java 8 field Port.
  Other native modules stay OFF.
- **R704:** same-world No Hurt Cam MAX-sentinel lease and Anti Debuff action
  operate in two independent disposable game Ports. A failing effects
  write must not strand the other module's reversible field restoration.
- **R705–R707:** the existing CMake Java 8 stage and dedicated Actions
  workflow compile and execute the three additional regression tests;
  source-contract checks reject missing native admission and replay guards.

## Explicit non-claims

These tests use first-party JNI policies and in-memory Ports, not a live
Minecraft renderer. Original Slinky event-18 dispatch remains UNVERIFIED.
The fifth native module is separately consented and disabled by default.
Original GUI-to-game parity and the remaining 66-module target are pending.
