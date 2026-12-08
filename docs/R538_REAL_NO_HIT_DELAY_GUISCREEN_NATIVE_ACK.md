# R538 — real GuiScreen No Hit Delay button → independent native JNI ACK

R536 gives the recovered C++ No Hit Delay source policy its own
real JNI owner. R537 connects a strictly isolated local Forge 1.8.9
primary mouse event to the exact `leftClickCounter=0` game field
action, only after the native owner proposes cooldown clearing.

R538 adds a **real Minecraft GUI button** to that SAME native
module owner. It does not create an alternate preview-only
enabled flag or a separate game action path.

## Explicitly gated local use

R538 requires all R537 isolation conditions:

- `-Dslinkywinky.r537NoHitDelayTrial=true`
- `SLINKYWINKY_R537_LOCAL_ACTIONS=1`
- Dummy username `R537Offline`
- New empty TEMP game directory matching
  `slinkywinky-r537-independent-forge-*`
- JDK 8 and an isolated Forge 1.8.9 integrated singleplayer client

Plus the additional opt-in:

```text
-Dslinkywinky.r538NoHitDelayGui=true
```

The standard Forge preview and any normal user profile remain
untouched. Enabling only the GUI flag while omitting its R537
native owner fails closed during Forge initialization.

## Original owned UI callback

The user's normal **F11** key opens
`ForgeR538NoHitDelayScreen` with
`Minecraft.displayGuiScreen` rather than toggling JNI directly.

The screen creates one real `GuiButton`. Its status is read
from `R536NoHitDelayNative.state` on the same game client
thread and always distinguishes `requested` from `active`.
The actual Minecraft `GuiScreen.actionPerformed` callback
passes the current screen/world/player/Minecraft identities
to the independent `R538NoHitGuiRequestGate`.

The gate rejects stale screen identity, foreign threads,
replaced player/world/game, missing client-thread ownership,
out-of-order/duplicate clicks, contradictory native states
and wrong JNI generation. Because a new R536 native owner
has not observed any click yet, generation **0** is allowed
only as the exact pre-event JNI generation. After the first
normal in-world source click, JNI generation must instead
match the current user world epoch.

Once the gate authenticates a click, the same native owner
receives `request(!prior.requested)`; the GUI accepts
success only after an **independent readback** shows the
native requested bit actually changed. It never uses the
button label as state authority. Escape or session end
closes and retires the screen gate.

While the screen is open, R537 refuses any Minecraft
click-counter action. Returning to the world allows
the existing R537 source path to evaluate ordinary
primary mouse events with the same native selection.
No attacks, swings, key presses or packets are produced
by the screen.

## Executable tests and limitations

`r538_java8_real_no_hit_gui_native_ack` runs the exact
production receipt gate in Java 8 with two valid
native-ACK cycles and **16 negative scenarios**:
stale/alien source objects, foreign game thread,
mismatched world epoch, active-without-request,
duplicate/unsolicited callbacks, invalid ACK,
wrong native generation, and retired GuiScreen.

The experimental `forge189.yml` workflow must compile
and package both the actual Forge screen and the gate,
alongside R536 and R537 native/action classes.

The tests do not provide physical mouse input or
actually launch a Minecraft game process. A separate
explicit, user-authorized isolated Forge run must
verify click-driven requested state, native active
transition, actual cooldown readback, disable and
world/GUI teardown before live in-world acceptance
can be claimed.

R538 is a **second module integration candidate**,
not the final authenticated original standalone
client. All 66 registered modules are not reconstructed;
PR #5 remains an unmerged draft.
