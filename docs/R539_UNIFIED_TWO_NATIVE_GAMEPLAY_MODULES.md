# R539 — one isolated Minecraft 1.8.9 runtime for two native modules

Before R539, the No Jump Delay trial required the named
`R533Offline` dummy profile and `slinkywinky-r533-...` TEMP
game directory. The No Hit Delay trial required a *different*
`R537Offline` profile and `slinkywinky-r537-...` directory.

Even though each feature compiled, these mutually exclusive
profiles prevented both functional candidates running together.
R539 adds an **independent, explicit two-module integration
profile** for the same isolated Forge 1.8.9 client.

## Exact shared profile

Every one of these conditions is required:

```text
-Dslinkywinky.r539UnifiedNativeProfile=true
-Dslinkywinky.r533NaturalJumpTrial=true
-Dslinkywinky.r534NaturalJumpGui=true
-Dslinkywinky.r537NoHitDelayTrial=true
-Dslinkywinky.r538NoHitDelayGui=true

SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS=1
Minecraft session username = R539Offline
gameDir = %TEMP%/slinkywinky-r539-independent-forge-<unique>
```

The GUI flags are optional for native hotkey selection but are
the intended combined test. Both underlying gameplay modules
are **required** when requesting the shared R539 mode.

`R539UnifiedLocalProfile.current` verifies exact opt-ins and
consent, and checks the **canonical** game directory is an
immediate child of the system TEMP directory, with a tightly
bounded alphanumeric/dash/underscore suffix. Nested paths,
normal user identities, old single-module profiles, symlink
escapes, missing consent or half-enabled R539 are refused.

The R533 and R537 constructors retain their original
single-module acceptance conditions for separate isolated
tests, and now also accept this exact independently consented
R539 profile. No normal Minecraft profile can be implicitly
upgraded to module-write authority.

## One actual client, two native module owners

On the exact same Minecraft client Java8 thread and
WorldClient instance:

- **F10 / No Jump Delay:** The existing R533/R534
  four-module `SprintObservationProbe` native JNI owner
  is restricted to No Jump Delay, and the same
  `OwnedModuleActions` transaction clears only the
  original `jumpTicks` field. The physical Space key
  is observed for hop evidence; cooldown clearing is
  source-faithfully independent of holding Space (R535).
- **F9 / No Hit Delay:** The separate recovered C++
  `NoHitDelayController` native JNI owner evaluates
  original-shaped event-14 source data. The existing
  R537/R538 callback can clear only the original
  `leftClickCounter` field after a real Forge mouse
  source event, native decision, and same-world
  Java action-fence acknowledgement.

The F9 selection key replaces F11, which Minecraft uses
for fullscreen. Both modules start OFF and require
separate real GUI or hotkey native ON/OFF requests.

The native modules have independently owned session
handles and world epochs and do **not** share a
module-activation bit. Their only allowed field
writes target different original Minecraft fields.
Open screens suspend gameplay writes from both module
action ports, avoiding stale GUI/world crossover.

## Regression and actual acceptance

`r539_java8_two_native_modules_unified_profile`
exercises the actual shared-profile identity logic,
including normal-user refusal, missing/native-half
selection, legacy profile denial, nonexact consent,
canonical TEMP-root enforcement, path traversal and
nested-directory refusals. The Forge 1.8.9 CI
workflow must package this profile class alongside
all earlier R533–R538 native owners, GUI controls and
Minecraft field-action ports.

For a **user-authorized manual in-world test**, create
a brand-new isolated Forge 1.8.9 directory with the
exact dummy identity and flags. Open local singleplayer,
F10 native GUI-enable No Jump Delay, F9 native
GUI-enable No Hit Delay, then close both screens.
Hold ordinary Space to observe repeated jumping and
click with the default primary mouse binding to
observe source-owned cooldown clearing. Toggle both
OFF again, leave the world and inspect independent
native owner and game-field receipts.

CI builds and Java 8 source-fence tests do not constitute
a physical input or actual in-world acceptance run.
The combined profile still uses the **experimental
Forge test vehicle**, not the original standalone
SlinkyWinky injected runtime. Its two native sessions
and separate GUIs are not yet one recovered original
66-module manager/ClickGUI. The remaining modules
and original-event provenance are unresolved;
draft PR #5 remains unmerged.
