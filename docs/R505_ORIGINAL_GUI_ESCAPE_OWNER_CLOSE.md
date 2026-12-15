# R505 — source-bound ESC closes only on original client game tick

R503/R504 define and mount an original-name `r503 extends axu`
on the source-admitted original Minecraft 1.8.9 classloader and
client input tick. The original source-verified keyboard callback
`axu.a(CI)V` previously counted events without interpreting key
identity, so a first-party GUI with an unhandled ESC would remain
open until the finite 6-tick expiration.

R505 retains vanilla first: generated keyboard override always
calls `super.a(char,int)` before forwarding only a primitive,
bounded callback observation to the first-party Java bridge.
Only LWJGL KEY_ESCAPE=1 establishes a one-shot **close intent**.
All event authority is bound to the exact first-party screen,
original client thread and same world/player epoch. On ESC,
the bridge cancels held and pending mouse candidates; it
cannot issue JNI module toggles or game field writes.

The next admitted `ave.s()V` client tick consumes ESC and closes
the screen via the existing `OriginalVanillaScreenOwnerPort`
only if that exact screen is still current. If vanilla super
already switched to a newer GUI, the existing owner fence
preserves the successor instead. An unrelated key does nothing
and a foreign-thread callback has no receipt lease.

`r505_java8_original_gui_escape_owner` exercises the generated
first-party subclass against an original-name abstract axu source
fixture, foreign-thread ESC denial, ordinary-key refusal, a pending
mouse candidate invalidated by ESC, and exact owner-thread
close/retirement. It explicitly does NOT prove hardware keyboard
delivery to a real Minecraft JVM; the finite first-party overlay
still has no native GL11 menu or module owner request/ACK.

The standalone agent remains opt-in:
`minecraft-original-guiscreen-mount-r504`. R505 adds behavior
to that bounded mode without enabling it by default.
