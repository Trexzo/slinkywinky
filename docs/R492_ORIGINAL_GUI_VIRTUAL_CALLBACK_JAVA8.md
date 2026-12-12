# R492 — first-party GuiScreen virtual callback proof (Java 8 fixture)

R491 requires an exact first-party original `axu` subclass identity.
R492 now demonstrates that an ASM-emitted Java 8 subclass of an
original-*shaped* `axu` can receive draw, mouse and keyboard virtual
method calls, delegate every call to the original superclass, and
publish **copy-only bounded counters** to a screen-identity-checked
owner-thread receipt.

- `OriginalVanillaGui189SubclassFactory`: emits the disposable
  `r492` class extending `axu` with methods corresponding to the
  three R490 descriptor families, for this test only. Its generated
  methods call `super` first and only then notify the passive bridge.
  The class identity is currently restricted to `r492`; not usable
  for arbitrary live classloader injection.
- `OriginalVanillaGuiEventBridge`: ThreadLocal bounded session of
  at most 32 source-authenticated callback counts. It requires the
  exact R491 screen class and R488 same world/player epoch. It copies
  no coordinates, characters or player/game object pointers.
  It never suppresses vanilla input or touches JNI.
- The disposable `axu` now has executable original-shaped
  three-argument GUI methods that increment a superclass call field.
  This lets the test verify that original GUI callbacks still run
  before any diagnostic receipt.
- `r492_java8_original_gui_virtual_callback_receipts` verifies
  draw/mouse/keyboard callback types, original superclass preservation,
  foreign-thread rejection, rejection after world replacement,
  same-owner close and exact receipt cleanup.

**Limits:** Method names here are synthetic fixture choices and DO NOT
prove the original obfuscated 1.8.9 virtual dispatch mappings.
R490 exact-jar metadata verification, original caller/callsite
inspection, actual Minecraft-owned screen class loading, physical
mouse/keyboard acceptance, renderer and GUI thread safety, source
gesture ownership, native module ACK and unload restoration remain
separate live acceptance gates. The production injector never calls
this emitter or bridge; no game module is enabled.
