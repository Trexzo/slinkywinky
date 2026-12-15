# R530 — real disposable Java 8 VM passive owner-capture test

R529's source-shaped Java 8 test validated the three-phase original
mouse admission fence through a fake Instrumentation API. R530 runs
the exact same production R528 passive transformer and R529 owner
identity fence with **real java.lang.instrument.Instrumentation**
on a standalone disposable Java 8 HotSpot JVM.

## Test-only execution

`tests/r530-real-jvm-passive-agent.mf` registers
`R530ActualJvmPremainAgent.premain`, using
`Can-Retransform-Classes: true`, in the test-only
`slinkywinky_r530_test_agent.jar`. The process also requires
`SLINKYWINKY_R530_DISPOSABLE_FIXTURE=1`, the exact
`-javaagent:...=R530_DISPOSABLE_PASSIVE_ONLY` option and a fixed
fixture main class. This agent is not packaged with the production
instrumentation artifact.

`r530_java8_actual_vm_passive_capture` runs the disposable JVM
from CTest. Its application classes are two small Java8 fixture
classes, **not** Mojang `ave` or `axu`:

1. Verify baseline fixture behavior and source resource.
2. Start the genuine R529 classloader/CodeSource/same-object
   admission session using the JVM's actual loaded-class inventory.
3. Retransform two loaded fixture classes via R528's actual passive
   transformer, confirm removal, and validate bytecode-shape parity.
4. Repeat the entire session on the same JVM and confirm neither
   fixture behavior nor source execution shape changed.
5. Define a duplicate-name class in a foreign classloader. The
   original class object remains usable but a new admission must
   fail because the real JVM loaded-class inventory now contains
   the foreign duplicate.

This adds a different level of evidence than R528's fake
Instrumentation tests: actual JVM class retransformation and
transformer cleanup are exercised on a disposable process. The
test remains opt-in, read-only and contains no original Minecraft
game bytes, physical input or native gameplay actions.

## Unresolved

This is **not** a successful live Minecraft class admission.
The SHA-pinned Mojang source audit R526 and fixture verifiers
R527–R529 remain required. Actual original-client runtime
verification awaits an explicitly authorized test on the user's
Minecraft JVM. The original-game Sprint owner remains disabled;
the complete 66-module reconstruction is not yet demonstrated.
