# R485 — original Minecraft GuiScreen opening source admission

The retained ClickGUI's physical original-client input owner is still
unverified. R171/R194 showed that intercepting only a LWJGL mouse or
keyboard queue is not an adequate input-capture strategy: many original
Minecraft input consumers run elsewhere.

Minecraft 1.8.9's own `GuiScreen` lifecycle is a more appropriate
owner for future modal input, as independently demonstrated by the
isolated Forge 1.8.9 R212 experiment. R485 performs **original Mojang
JAR source metadata admission**, not an original runtime input hook.

The exact, independently SHA-1-pinned original `1.8.9.jar` source
audit now requires:

- Original `ave` contains current screen field `m:Laxu;`
- Public static, executable singleton getter `A()Lave;`
- Public instance, executable screen-opening method `a(Laxu;)V`
- The referenced screen class is exactly `axu`

Malformed method shape, missing entries, wrong screen descriptor, wrong
class identity and static/instance confusion are rejected by synthetic
negative controls. The original-game auditor reports
`R485_ORIGINAL_189_GUI_SCREEN_OPEN_STATIC_PASS` only after verifying
official-source JAR length and SHA-1 and running the source checks. The
auditor never writes, exports or redistributes game binaries.

**Not yet implemented:** loading a reconstructed `axu` subclass into
the admitted original classloader, invoking original `ave.a(Laxu;)V`
on Minecraft's game thread, authenticating the resulting screen-owner
identity, connecting its input events to the native module manager and
restoring the prior original GUI after stop/world loss/focus loss.

No code in R485 calls the opener, captures physical input, changes the
original client's screen, or enables a module. The exact-head official
JAR CI must PASS independently before this method is accepted as a
grounded candidate for the original runtime port.
