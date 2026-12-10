# R1270 — original source -> real R211 native module owner

This introduces an isolated, real C++ module-owner source boundary.

The first-party R211 `SprintObservationPreview` is used directly. Its
historical Sprint ON initialization is explicitly reset to OFF; the
owner will admit original-source logical tick sequences 1..36,000 only,
with consistent world lease (generation 1), bounded jump cooldown,
finite forward movement and the Java source's own item-use and sprint
readback. It admits one source tick and returns native requested,
active-in-current-source-world and policy-proposal masks for No Jump
Delay and Sprint. Replay, foreign-thread callers, native-owner failures
and invalid movement permanently reject further source commands.

Native policy proposals and module-state acknowledgements are NOT
Minecraft field writes. The JNI symbol family
`nativeR1270OriginalOwnerOpen/Tick/Close` exposes the owner via opaque
monotonic handles and a five-long immutable acknowledgement array.
It cannot accept JVM pointers or synthesize original game callbacks.

Root CTest `r1270_original_two_module_cpp_owner` exercises the real
first-party C++ engine through disabled, Jump, combined, Sprint,
disabled, replay, invalid and foreign-owner transitions.

**Remaining integration:** the Java agent's separately gated original
`ave.s()` callback must bind these JNI calls using real source input
values and refuse field writes without a matching native receipt.
No new operator mode is exposed by this commit; existing R1264 Java
actions remain unchanged. Actual game runtime acceptance, original
ClickGUI authority and 66-module reconstruction are unverified.

## Reconciliation after native Java integration

At assessed source commit `b1b460c12625dcc1e1ecbe38a964bfa99a586a70`, `OriginalVanillaNoJumpDelay189Trial` calls the real native R211 owner before Java field actions when its separately gated `nativeOwnerMode` is active. The Windows loader and `AttachMain` have **not** yet exposed that dormant mode, and no authorized original standalone real-game JNI acceptance test establishes parity. The prior text saying Java still needs a JNI connection refers to an earlier revision. A source-wired JNI proposal is not an enabled or released original module.
