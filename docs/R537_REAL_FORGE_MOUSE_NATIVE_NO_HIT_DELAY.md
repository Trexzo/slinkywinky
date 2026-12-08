# R537 — first-party No Hit Delay native JNI → real Forge 1.8.9 cooldown action

R536 introduced an independent Java 8 JNI owner for the
first-party C++ `NoHitDelayController` event-14 proposal.
R537 connects that output to the actual Minecraft 1.8.9
`Minecraft.leftClickCounter` field in an explicitly isolated
Forge local singleplayer source callback.

## Opt-in and isolation

Nothing is enabled in the ordinary read-only preview.

The separate R537 trial requires ALL of the following:

- `-Dslinkywinky.r537NoHitDelayTrial=true`
- `SLINKYWINKY_R537_LOCAL_ACTIONS=1`
- Minecraft dummy session username exactly `R537Offline`
- A new empty gameDir under
  `%TEMP%/slinkywinky-r537-independent-forge-*`
- JDK 8, Forge 1.8.9, the first-party `slinkywinky_jni`
  native library and an integrated **singleplayer** world

`F11` is registered by the trial as a manual **native
No Hit Delay ON/OFF** request. The module starts OFF and
every native request requires an independently read
`R536NoHitDelayNative.State` ACK.

The game callback is
`net.minecraftforge.fml.common.gameevent.InputEvent.MouseInputEvent`,
posted by Forge on the ordinary Minecraft input path.
For this strict candidate the attack binding must remain
the default left mouse button (`KeyBinding.getKeyCode()==-100`)
and `Mouse.getEventButton()==0` must be a **pressed** event.
It never calls `Mouse.next`, synthesizes an event, consumes
`KeyBinding.isPressed`, replays a packet or swings an arm.

## One source attack event

When genuinely in an isolated local WorldClient:

1. Verify the exact game/player/client-thread identity, no GUI,
   the current world generation, and a requested native owner.
2. Resolve and read the private original Minecraft 1.8.9
   `Minecraft.leftClickCounter` integer field using one of
   the exact MCP/SRG field names
   `leftClickCounter`/`field_71429_W`.
   No guessed offset or change of field type is accepted.
3. Observe the current `objectMouseOver` target kind, using-item
   status, positive click source, and cooldown value.
4. Send a typed, monotonically sequenced event-14 observation to
   the **same R536 C++ JNI No Hit Delay owner**. Default mode 0
   evaluates the recovered source policy without a Java mirror.
5. The native decision must be admitted, requested, active,
   current-generation, and explicitly propose
   `clearClickCounter=true` with no swing proposal.
6. `R537ClickCooldownLease` independently checks the exact
   world/player/Minecraft identities, owner thread, GUI state,
   positive pre-write cooldown, monotonic input event sequence
   and native generation/proposal.
7. Only then may `ForgeR537ClickCooldownPort.clearExact`
   verify the observed cooldown is still current, write
   `Minecraft.leftClickCounter=0`, and read back exactly 0.
   The lease records the actual write, never a mere proposal.
8. The implementation prints
   `R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR`
   including source epoch, input sequence, before/after
   cooldown and native requested/active bits.

Disabling F11 prohibits subsequent proposals and actions.
World/player changes, leaving singleplayer, wrong thread,
native failure and game-field uncertainty close the local
trial rather than transferring old-world authority.

The selective mode-1 native policy can propose an arm swing,
but R537 intentionally does NOT enact it. That is a separate
source behavior requiring original-combat callback parity.

## CI, and what it can prove

- `r536_java8_native_no_hit_delay_source_policy` runs real
  first-party JNI C++ owner/policy tests in Java 8.
- `r537_java8_real_click_native_action_owner_fence` exercises
  independent Java8 owner/action negative cases: source
  replay, wrong generation, alien world/player, GUI open,
  multiplayer, denied native selection, zero cooldown,
  swing-only proposal, foreign thread and closed session.
- The full experimental `forge189.yml` workflow compiles
  the new MouseInputEvent integration and verifies the
  actual port, owner and trial classes are in the Forge JAR.
- The original C++ policies, native module GUI and
  standalone injection tests remain separate required gates.

CI build results are **not a live physical mouse click**.
The actual Forge 1.8.9 local player must exercise normal
F11 enable/disable, genuine left clicks against an observed
positive cooldown, same-field readback, GUI suppression,
and world teardown before R537 is counted as a real in-world
acceptance. Source-event priority in the original SlinkyWinky
client is not established by this Forge test vehicle.

The original 66-module reconstruction remains incomplete;
PR #5 remains an unmerged draft.
