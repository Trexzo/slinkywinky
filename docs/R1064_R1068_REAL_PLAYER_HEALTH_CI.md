# R1064–R1068: second real Minecraft world, changed live dummy health

The accepted R1063 baseline is **41/41 GitHub PR checks PASS**.
This new isolated R1064 CI lane retains all two-world native R299/R308
style, real OpenGL and event26 acceptance. It is not enabled in the ordinary
Forge preview or the standalone client. Only the explicit
`SLINKYWINKY_R1064_DYNAMIC_HEALTH_CI=1` in GitHub Actions, together
with the prior R1056 Gradle opt-in and canonical TEMP world, permits the
new field write.

After 32 real native-styled OpenGL frames in WorldClient two, its known
client-side test `EntityOtherPlayerMP` changes health **12 -> 8** on
the actual game client thread. This is the only additional game-world
write. Source/JNI must observe the next tick and the normalized health
must advance from **14/22 to 10/22**; raw absorption stays **2**
but its native normalized value changes from **2/12 to 2/8**.
Stale source ticks are not counted. The second world completes another
32 independently checked styled frames and native event26 retirement
with the same C++ JNI session. The old R1056 lane remains unchanged.

Dedicated CI requires ordered real-game field-write, native event7,
two-health GL and world retirement receipts. Source mutation tests reject
wrong-world ownership, fake field updates, stale native ticks and fake
rendering. Until exact-head game CI passes this is *implemented but
not accepted*.

**Limits:** synthetic client-world player only; no real remote player,
no commercial UI or pixel comparison, no original standalone native
event dispatcher, no proof of original Slinky user settings or 66
modules functioning in the shipping client. Draft PR #5 remains open.

## R1075–R1077: first live health-transition failure and real source readback

The first exact-head R1074 genuine Minecraft run reached the second
WorldClient and its real synthetic player, then changed the field from 12 to
8 on the client thread. It did **not** finish the 64-frame acceptance: the
immediately following native event7 Player ESP row still had the old
normalized health. The source contract passed; the game job correctly
failed rather than accepting the old row. An unrelated old Forge chunk
load NullPointerException was also present in the game log; neither issue
is evidence of commercial original-client behavior.

R1075 now observes the actual **subsequent R300 PlayerTick source receipt**
independently of JNI, including one non-self player with raw health=8,
maxHealth=20, absorption=2, a strictly newer source tick and the same
two-world owner. It fails if the real source readback does not match.
The R1064 event7 check may ignore a stale *old* health JNI row for at most
**12 distinct source ticks**. Such frames do **not** count toward its
remaining 32 native-styled acceptance frames. The native row still must
reach exactly **10/22** health and **2/8** absorption on a newer source
tick, then complete a full 64 positive GL frames and native event26
retirement. A new ordered CI log witness proves the raw R300 readback
happened before native confirmation; more mutation tests forbid skipping
raw health, weakening boundedness or faking the log.

All temporary health/source state now resets on preview start, stop and
the first-to-second-world boundary. The original R1056-only mode remains
unchanged. **R1077 remains unaccepted until its own exact-head
source and real-game workflows pass.** This does not claim the original
standalone injector, original GUI or any of the 66 modules are complete.

## R1079–R1081: C++ normalization corrected from live failure

The real R1074 game failure was traced to an invalid acceptance assumption,
not a demonstrated failure of the first-party C++ JNI health update.
`PlayerEspController::update()` defines two distinct normalized values:

- `screenHealth = clamp((rawHealth + rawAbsorption) / (maxHealth + rawAbsorption))`
- `screenAbsorption = rawHealth == 0 ? 0 : clamp(rawAbsorption / rawHealth)`

For the authorized CI dummy, changing raw health **12→8**, with
maxHealth=20 and rawAbsorption=2, changes screen health **14/22→10/22**
and screen absorption **2/12→2/8**. The earlier real-game test wrongly
expected the latter to stay 2/12, explaining its generic
`R1028 source event7 native Player ESP health mismatch` exception.
The accepted old R1027/R1056 profiles retain their original
14/22 and 2/12 contract. The new dynamic profile now checks the true
C++ denominator, independent R300 source readback, strictly newer
native event7 and 64 positive GL frames. A dedicated adversarial test
rejects restoring the old absorption denominator.

This implementation remains **pending a fresh exact-head R1081
real-game GitHub verification**; no original standalone module or
commercial pixel parity is claimed.
