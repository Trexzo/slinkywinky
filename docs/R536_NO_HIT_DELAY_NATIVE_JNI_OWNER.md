# R536 — No Hit Delay native JNI owner (second functional-module track)

The reconstructed SlinkyWinky module matrix lists No Hit Delay as an
offline C++ event-14 decision model. This milestone exposes the
**existing first-party native policy**, not a new unverified heuristic,
through a separate Java 8 JNI session for later real-world action
integration.

## Native boundary

`reference_compat/src/r536_no_hit_delay_jni.cpp` links into the
existing `slinkywinky_jni` artifact. It consumes the recovered
`NoHitDelayController` policy unchanged:

- Default mode 0: a primary attack click with positive original
  `leftClickCounter` produces a proposal to clear the counter.
- Selective mode 1: a miss may propose an arm swing instead;
  if already using an item it proposes neither; a non-miss can
  propose cooldown clearing.

All of these are **decisions only**. Native code cannot press a
mouse button, swing, send a packet, rewrite a Minecraft class
or change a field. In particular, the optional swing proposal
is not enacted by R536.

The independent JNI owner uses a fresh, monotonic handle and
is bound to the Java 8 creation thread. `request(enabled)`
changes native requested state and exposes an independently read
requested/active/generation snapshot. `evaluate` checks a
strictly increasing source event sequence and nondecreasing
world generation, and validates a typed context:

```text
[inGame, realAttackClick, observedLeftClickCounter,
 mode0or1, targetPresent, targetTypeOrdinal, usingItem]
```

It rejects contradictory flags, absent world on a claimed click,
invalid target/type, bad counters, cross-thread calls, stale
generation and replay. A world generation change or module
disable retires prior active source authority. The four-module
`SprintObservationProbe` ABI is not modified.

## Java 8 executable JNI acceptance

`java/dev/slinkywinky/R536NoHitDelayNative.java` is a
real JNI owner wrapper with strict result-shape and state ACK
checks, not a local Java reimplementation.

`r536_java8_native_no_hit_delay_source_policy` executes a
test JVM which loads the **actual C++ JNI library** from
the same CI build and verifies:

- Initial native module OFF and positive enable request ACK.
- Mode 0 cooldown clear, selective miss/swing proposal,
  using-item suppression and non-miss cooldown clear.
- No-click observation, zero cooldown and disabled module
  cannot generate a game action.
- New source world generation admission, stale/replayed
  source refusal, malformed typed input and foreign
  Java thread rejection.
- Native owner closure and no game field or input writes.

The Forge 1.8.9 JAR build also packages the Java native
wrapper for the next explicitly gated in-world module action.

## Original-client verification still needed

Minecraft 1.8.9 has a specific original left-click cooldown
field, `Minecraft.leftClickCounter` (SRG
`field_71429_W`). An isolated Forge source port must next
inspect that field on genuine user mouse input and apply only
the C++ owner-approved zero-cooldown proposal.

R536 does **not** register such a game callback, observe
physical mouse input, alter a cooldown, or enable any
new default module. It cannot certify original injected
Slinky callback order or event-14 priority and is not
evidence of multiplayer or original standalone parity.

No change to the original source `ave` or any game
process is made. Draft PR #5 remains unmerged; the
full 66-module reconstruction is not complete.
