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
