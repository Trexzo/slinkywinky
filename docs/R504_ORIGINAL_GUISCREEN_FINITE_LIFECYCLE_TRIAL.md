# R504 — finite, original game-thread-owned first-party GuiScreen trial

R503 adds a separately opted-in, fixed `r503 extends axu`
source-shaped class definition inside the original Minecraft
ClassLoader. R504 is a **different explicit mode**:

`minecraft-original-guiscreen-mount-r504`

After completing R502 loaded-original `ave/bfk/axu` SHA and
same-classloader admission, and defining `r503` via R503's
fixed, one-time class definition boundary, R504 installs a
finite `ave.s()V` method-entry callback on the ORIGINAL
Minecraft client thread. It uses exactly the existing R240
SHA-pinned source and loaded-bytecode execution-shape policy,
a one-shot removable Java 8 `ClassFileTransformer` and
the existing `OriginalVanillaScreenOwnerPort`.

Only after observing a real original game tick will the
callback attempt to open `r503`, and only if world/player are
both present and vanilla has no other GUI active. The owner
records the original screen and world/player identities;
the R492–R499 bridge can count and pair genuine virtual
mouse callbacks (without consuming vanilla's own handling).
Within six subsequent owner ticks it invokes original
`ave.a(null)` only if its own screen is still current.
A successor vanilla screen, logout or world/player change
invalidates input and must not be clobbered.

After owner cleanup, the separate supervisor removes
the weave, retransforms the game class and checks the
original SHA-pinned execution shape. If the screen cannot
be proved closed by its own admitted game thread or
bytecode restoration is unconfirmed, it retains the
existing agent re-attach gate. The observer never calls
`displayGuiScreen` on a background thread. A 128-tick
admission limit avoids waiting indefinitely for a game
world when the menu is open.

The disposable Java 8 CTest
`r504_java8_original_gui_finite_mount_trial`
exercises real `OriginalVanillaScreenOwnerPort` open/close
plus generated `r503` virtual mouse callbacks against a
source-shaped Java fixture. This test does not execute
the real Minecraft process or a hardware mouse event.

**Important:** this milestone is a finite, explicit
lifecycle ACCEPTANCE experiment, not a persistent ClickGUI
or a complete reconstructed client. It contains NO native
`GuiModuleControlHandoff` calls, module activation, packet
changes, or actual native menu painting. The live original
1.8.9 owner/renderer/input and unload restoration still
need separately observed receipts. The CI fixture does
not constitute a live original-game acceptance result.

## R504.1 original process reuse guard

The exact `r503` class defined by an explicit R503 run can now be reused
by a later separately opted-in R504 run in the **same admitted JVM**,
without attempting a second `ClassLoader.defineClass`. Reuse requires
the identical original `axu` Class object, original classloader and
our own previously defined `r503` Class identity; a foreign loader
or a duplicate unknown definition remains denied.

A trial that never actually opened the first-party GuiScreen
is now **not** accepted merely because its passive original tick
hook was cleanly restored. The report must distinguish a clean
no-world/no-GUI run from a successful mount/close trial.

## Source-owner teardown acceptance boundary

The original `ave.s()V` GUI trial does not treat an off-thread callback or
supervisor timeout as evidence that an owned GuiScreen or JNI session was
closed. A timeout requests the existing game-owner callback to close and
allows a bounded acknowledgement attempt; the callback checks the request
before any new GUI opening, input, native observation or painted frame.
A foreign callback only requests shutdown and cannot retire the original
source hook. If owner-side cleanup is not acknowledged, the supervisor leaves
the hook and the agent admission gate in quarantine rather than restoring
bytecode that the only owner may still need for cleanup.

The original read-only JNI owner now attempts native close at most once. A
failed or throwing close preserves its opaque identity and source lease;
it never exposes another paint snapshot, retries the ambiguous operation,
or reports success. R513/R514 Java8 fixtures cover the close failure and
supervisor/foreign callback paths. This does not establish original-client
runtime acceptance or historical parity.

## Failed original screen close: preserve the owner's retry lease

The R489 original `displayGuiScreen(null)` screen-owner contract explicitly
permits a no-op close: if the exact first-party screen remains current, it
retains its cleanup identity so the original game thread can retry. The
mounted R504 trial previously called `finish(false)` and disabled itself on
this outcome; the retained bytecode hook could no longer exercise that retry.
Now `finish()` defers terminal retirement while its screen port is not yet
retired, requests source-owner stop, and leaves original game ticks limited
to the close-retry path. No new WGL frame, input candidate, native observation
or gameplay action is processed after the first failed screen close.
After a successful retry, source-owned JNI cleanup occurs exactly once.
The independently verified replacement-screen case treats an already retired
port as closed even when `closeOwned()` deliberately returns false to avoid
clobbering the vanilla successor. R514 tests exercise both branches with the
existing Java8 source-shaped game and native fake; original standalone parity
remains unverified.

## Source-owned GUI lease / native observation foreign-thread fence

The original vanilla screen lease and native Sprint observation probe now
reject foreign callers BEFORE reading or mutating owner-thread-only fields.
The native probe previously treated a direct foreign `onOwnerTick()` as a
terminal refusal and cleared its live owner snapshot; this let an unrelated
thread poison a still-valid original-source lease. It now rejects the foreign
call without mutating the probe or invoking JNI. Foreign close and snapshot
queries likewise refuse before reading owner status. The existing mounted
trial still treats a foreign original *game callback* as an owner-stop
request, with actual GUI and JNI close deferred to the real game thread.

The original `OriginalVanillaScreenOwnerPort` checks ownership before its
started/retired/opened-screen reads in open, close, screen identity and action
queries. Original R486/R513 Java8 fixtures exercise concurrent foreign
open/close/query denial while a live source owner advances, then prove owner
close executes exactly once. These are source-shaped regression tests, not
an authenticated original Minecraft standalone gameplay receipt.
