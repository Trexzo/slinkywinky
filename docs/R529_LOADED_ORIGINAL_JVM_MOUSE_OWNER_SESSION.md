# R529 — complete loaded-original JVM mouse-owner admission session

## Purpose

R526 proved the exact SHA-pinned Mojang 1.8.9 static mouse input
callsite chain; R527 added passive admission of loaded `ave` and
`axu` VM execution bytes; R528 made passive capture and cleanup
fail-closed. R529 joins those phases into a **read-only owner
identity session**, not a new mouse hook or gameplay authority.

## Three-phase ownership fence

`OriginalMouseAdmissionSessionFence.begin` snapshots the already
R502-admitted classes before passive input-bytecode capture. It
requires exact unique Class<?> identities for the two named owners
in the current loaded-class inventory, a shared non-bootstrap
classloader, common CodeSource URL, current thread, and
retransformation/modifiability support.

`afterCapture` runs after R528 has confirmed removal of the
passive transformer, requiring the same owner identities and
classpath source assumptions. `afterValidation` repeats the
fence after R527 checks SHA-pinned resource contents and the
normalized running bytecode execution shape. Phase order is
strictly monotonic; neither replay nor a foreign thread may
advance the session. A successful session is exclusively a
**read-only validation receipt**.

Each phase calls `Instrumentation.getAllLoadedClasses()` again
rather than trusting a cached list. Same-name JVM classes loaded
by other classloaders, repeated identities or missing owners are
refused. Unrelated new classes and benign ordering changes are
permitted.

## Java 8 source-shaped regression

`r529_java8_original_mouse_session_fence` exercises the same
production three-phase fence via a fake Instrumentation API.
It creates a separate loaded Class of the SAME full name in a
child classloader and verifies that the foreign duplicate is
denied. It also checks missing/duplicate owners; wrong or
unsupported classloader/modifiability; post-capture and
post-validation changes; repeated/out-of-order phases; cross
thread advancement; harmless unrelated loaded types; and
fully valid three-phase completion.

These tests do not launch or attach Minecraft. The genuine
Mojang 1.8.9 runtime still requires a separately authorized
opt-in R527 live preflight run. CI success confirms fixture
behavior but cannot establish it happened on the user's PC.

No Sprint/gameplay action, physical input provenance,
original game class patch, native write or ACK is added.
Draft PR #5 remains unmerged and all-66-module gameplay parity
is incomplete.
