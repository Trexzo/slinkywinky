# R486 — dormant original vanilla GuiScreen owner transaction

The original-client ClickGUI is not live. R485 statically checks the
original Minecraft 1.8.9 `ave.a(Laxu;)V` method and `ave.m:Laxu;`
field. R486 provides a **dormant** Java 8 source-shaped transaction
for that method, compiled into the instrument JAR but not invoked
by any production attach, WGL or module controller.

The transaction binds only a classloader-matched `ave`/`axu` pair.
It requires external original source SHA and client-thread admission:
reflective method shape alone is not source authority. It permits one
custom subclass screen from the same loader only while no original
GuiScreen is open and both world/player are available. It remembers
screen ownership before invoking `ave.a(Laxu;)V`.

Owner-thread close invokes original `a(null)` only if this exact
screen remains current. If vanilla switched to inventory/options or
another screen, no stale owner can overwrite the newer screen. A
world transition does not excuse leaving a still-owned screen open.
Foreign threads, foreign classloaders, base `axu`, duplicate opens
and stale close requests are rejected.

The new disposable Java 8 test
`r486_java8_original_vanilla_screen_owner` executes a generated
original-name `ave.a(Laxu;)V` method and covers all these cases.
No real Minecraft client, physical input or native gameplay module
is used. No production path calls the port. It is not evidence that
the reconstructed ClickGUI actually opens in vanilla Minecraft.

Next: authenticate the source-defined first-party screen subclass,
install it only on an admitted original game-thread tick, observe
real vanilla mouse/keyboard events and restore the old GUI across
focus loss, world changes and unload. Only then link the owner ACK
to native module selection.
