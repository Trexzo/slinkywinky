# R467.1 — restore strict Java 8 JNI observation ABI

R467 CI found exactly one failing Windows suite: `native_agent_attach`,
at `NativeObservationSmoke`'s reflection lookup of the original
`nativeObserveFrame(long,long,long,int,double[],float[])` descriptor.
R466 had replaced that signature with two extra Sprint flags, which broke
the strict native observation ABI despite the new native owner test passing.

**Repair:** preserve and export the original six-argument JNI symbol.
It forwards with `sprintKnown=false,sprinting=false` (unknown rather
than an authenticated false observation) through the same safe native frame
admission and disabled module owner. The new, explicitly distinct JNI
`nativeObserveFrameWithSprint` carries authenticated source bits when the
Java 8 Instrumentation sampler supplies them. The original ABI and all
previous read-only HUD status APIs remain unchanged.

Negative controls now reject known Sprint state without a player and
sprinting without known status before the native observation ledger can
commit; the JNI test exercises both symbols and verifies known Sprint,
known idle, world loss, selection OFF, no native activation and revocation.

R467.1 does **not** make a Sprint gameplay module, input hook, or GUI
control available. Its purpose is compatibility and safe source admission.
