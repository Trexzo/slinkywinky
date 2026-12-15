# R481 — original vanilla GuiScreen fence for No Hurt Cam field actions

R478/R480 provide a bounded, explicitly opted-in, original Minecraft 1.8.9
renderer action and an event-driven old-player restoration path. They did not
distinguish a valid *in-world player* from a player whose VANILLA GUI was
open at the beginning or end of the source frame.

R481 integrates the existing SHA-pinned, source-shaped R173
`OriginalGuiScreenProbe` into that action boundary:

- Only after R73's original `ave`/`bfk` source and loader admission,
  the actual `ave.av→bfk.a(FJ)V` render owner binds
  `OriginalGuiScreenProbe.bind(game,loader)` and samples `ave.m:Laxu;`
  before allocating any `NoHurtCamFieldActions` transaction.
- An existing GUI, inaccessible screen field, mismatched classloader,
  refused owner, or unknown screen state **denies the entire write**. The
  tool does not guess that an opened screen is a SlinkyWinky ClickGUI or
  that an absent screen grants native gameplay authority.
- On the matching original renderer exit, the saved original entity's
  field is checked and safely restored FIRST. The read-only screen probe
  then rechecks the SAME owner. If a vanilla screen opened in the middle
  of the frame, no gameplay-success receipt is allowed, but a completed
  old-field restore still permits later source-bytecode cleanup.
- No GUI events are consumed, no LWJGL methods are hooked, and this
  screen-presence check is **not** a source-authenticated ClickGUI click,
  native module-owner selection, enable/disable switch, or gameplay input.

The executable Java 8 original-name ASM smoke expands the generated
disposable `ave` fixture with the original-shaped `m:Laxu;` field and
`axu` class. It checks refusal with an already-visible vanilla GUI,
and old-player field restoration plus rejected action success after a
GUI opens in the middle of the *actual transformed renderer body*.
All existing source, Java 8, Forge and native tests must still pass.
New negative-test receipt:

```
R481_ORIGINAL_GUI_SCREEN_FIELD_ACTION_FENCE_JAVA8_PASS alreadyOpen=denied midFrameOpen=restored_not_accepted nativeGuiAuthorization=absent
```

This correction narrows the one-frame **operator test**; it does not
make any of SlinkyWinky's original modules persistently active. An
original GUI input owner and native gameplay module authorization are
still missing from the standalone client. A successful disposable JVM
smoke is NOT live original-client acceptance.
