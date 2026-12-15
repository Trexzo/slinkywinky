# R528 — original mouse polling passive capture lifecycle regression

## Implementation

R527's explicit opt-in original Minecraft 1.8.9 mouse preflight now
uses the shared `OriginalMousePassiveCapture.capture` transaction
rather than maintaining its own independent passive transformer.

It uses **only** two already-admitted `Class<?>` objects from the same
non-bootstrap original game loader and requires both to be modifiable.
The transformer always returns `null`, so it never rewrites either
original class. It takes bounded (32 .. 1,000,000 byte) private copies
of the loaded VM classfile inputs and insists on exactly one capture
per owner identity and internal class name.

The transaction always attempts to remove its temporary transformer
when retransformation returns or throws. An uncertain registration,
failed removal, or thrown removal operation is reported as
`RendererLivePreflight.InspectorRemovalUncertain`, so R527's existing
Attach gate remains held and a second observer cannot be assumed safe.

Only after confirmed removal and exactly one unambiguous callback per
owner does the preflight compare original resource and execution shape,
using R527's existing pinned SHA/ASM checks.

## Executable Java 8 fixture

`r528_java8_original_mouse_passive_capture` injects a dynamic-proxy
`Instrumentation` double into the **actual R527 capture helper** and
executes two successful scenarios and 17 negative cases.

Positive tests check exact sample cloning, successful observer removal,
and the harmless presence of an unrelated foreign class callback.

Negative tests cover missing, duplicated, foreign or mismatched
class callbacks; wrong callback name/classloader; null, too-small,
or oversized capture bytes; failure during retransformation;
registration uncertainty; unconfirmed/throwing transformer removal;
unsupported or unmodifiable classes; identical game and GUI types;
and a bootstrap/foreign loader.

This fixture never launches Minecraft, starts Attach against another
process, loads native JNI, receives hardware input or enables Sprint.
It checks the observer's lifecycle rather than claiming its output
proves an original game was observed.

## Remaining acceptance

R526 original-JAR source polling and R527 synthetic bytecode tests
remain required. R528 itself does not establish real original-class
JVM acceptance: an actual user-authorized original Minecraft process
must execute the opt-in R527 preflight and produce a valid
post-removal source receipt before that claim is possible.

Neither actual physical mouse ownership nor post-apply native gameplay
ACK is proven. Sprint remains disabled and PR #5 remains an unmerged
draft. All 66 registered modules are not reconstructed.
