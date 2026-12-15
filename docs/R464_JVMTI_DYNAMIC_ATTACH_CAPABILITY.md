# R464 — Java 8 JVMTI dynamic-attach capability boundary

Evidence: R463 head `a8d898ba3c51b7b42372181c1b3c03bfa47f5d53`, Windows standalone agent workflow 47460857476: 213 of 214 CTest cases passed; R462 failed because Java 8 HotSpot returned JVMTI_ERROR_NOT_AVAILABLE (98) from AddCapabilities(can_generate_breakpoint_events).

## Verified scope of this patch

* Retains a **single JVMTI environment** for a native attachment. GetEnv(JVMTI_VERSION_1_0) creates a separate environment each time, so acquiring capabilities in one connection and setting breakpoints in another is invalid.
* Queries owned and potential breakpoint capabilities **before** committing the one-shot native tick lease.
* If the breakpoint capability is unavailable, reports `R464_JVMTI_BREAKPOINT_UNAVAILABLE`, releases the unused lease, disposes that environment and permits a later independent preflight. It does **not** install callbacks or any breakpoint.
* When capability admission succeeds, the tick probe still commits a non-reusable lease before any event callback or breakpoint installation. Existing failure/teardown fences remain.
* The disposable Java 8 R462 fixture now checks two consecutive capability-unavailable rejections and the absence of installation. It exits 77, which CTest reports as **Skipped**, not Passed. Any other unexpected rejection remains a failure.
* The existing successful positive attach path still requires 20 real callback receipts, a successful C++ engine probe, and successful event disable and breakpoint clear.

## Crucial remaining blocker

A skipped R462 positive test is **not proof** of standalone tick callbacks. The Java 8 JVM's runtime does not make this optional JVMTI breakpoint capability available to the dynamically attached agent. Future integration must choose and validate a supported callback path, such as a launch-time JVMTI agent or a separately proven Java 8 instrumentation bridge, before claiming vanilla game-thread integration. No gameplay mutations, module completion, injector parity, or original-runtime acceptance are established by this patch.

This patch intentionally keeps PR #5 in draft status.
