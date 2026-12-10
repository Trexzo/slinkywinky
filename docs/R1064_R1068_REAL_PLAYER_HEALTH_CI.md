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
must advance from **14/22 to 10/22**, keeping absorption at **2/12**.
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
reach exactly **10/22** health and **2/12** absorption on a newer source
tick, then complete a full 64 positive GL frames and native event26
retirement. A new ordered CI log witness proves the raw R300 readback
happened before native confirmation; more mutation tests forbid skipping
raw health, weakening boundedness or faking the log.

All temporary health/source state now resets on preview start, stop and
the first-to-second-world boundary. The original R1056-only mode remains
unchanged. **R1077 remains unaccepted until its own exact-head
source and real-game workflows pass.** This does not claim the original
standalone injector, original GUI or any of the 66 modules are complete.
