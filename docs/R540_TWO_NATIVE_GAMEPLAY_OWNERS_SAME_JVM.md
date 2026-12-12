# R540 — two genuine first-party native module owners in one Java 8 JVM

R533–R535 and R536–R538 established independent native module
state, field-action ports and real GuiScreen source callbacks for
No Jump Delay and No Hit Delay. R539 lets both paths coexist
in the same newly isolated Forge profile, but its source-only
profile unit test cannot prove that the *actual* JNI owners
remain independent inside one Java process.

R540 executes **both genuine C++ native modules** in ONE actual
Java 8 JVM, loading the same first-party
`slinkywinky_jni` library:

- `SprintObservationProbe`: genuine event-17 No Jump Delay
  selection, typed `observeModules` world frame, proposed
  `jumpTicks=0`, native requested/active/generation readback.
- `R536NoHitDelayNative`: genuine event-14 No Hit Delay
  selection, typed attack-source event, proposed
  `leftClickCounter=0`, independent JNI readback.

`r540_java8_two_real_native_owners_same_jvm` checks:

1. The source Sprint owner initializes with its own default
   Sprint selection. The test mirrors the isolated R533 source
   owner, explicitly selecting OFF for Sprint, No Slow,
   No Jump Delay and Anti Debuff before admitting any
   in-game source event; independent No Hit Delay starts OFF.
   R540.1 refuses any unrelated module left selected.
2. Both can enable independently in one JVM, evaluating
   source-shaped in-game event17/event14 observations for
   the same generation. JNI outputs are **proposals** only.
3. Disabling Jump does not disable Hit, and disabling Hit
   does not disable Jump. No shared native activation bit
   can accidentally control both modules.
4. A world-source generation change in the Jump owner does
   not silently advance the Hit owner; each separately
   advances after its own new source event.
5. The same real Java 8 non-owner thread is refused by
   BOTH native wrappers.
6. Closing Jump's JNI session leaves Hit fully usable;
   after independently closing Hit, neither native
   owner permits further access.

Both native wrappers and original C++ policies are used
without mocking or reimplementing either one in Java.

This is strong *multi-module native integration evidence*,
but it still uses synthetic source-shaped player data
rather than a running Minecraft process. The test
contains NO field/keyboard/mouse/packet writes, does
not reproduce the original commercial dispatcher,
and does not authenticate physical input. The R539
real Forge profile needs a separate user-authorized
in-world acceptance run with genuine Space/mouse/GUI
events and both independent disable/unload receipts.

Other registered modules remain partially reconstructed
or offline-only; full original standalone parity remains
unproven. PR #5 stays draft and unmerged.
