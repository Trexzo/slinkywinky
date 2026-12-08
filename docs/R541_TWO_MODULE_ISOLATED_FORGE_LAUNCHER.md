# R541 — existing isolated Forge launcher now supports the R539 two-module profile

## What changed

The established `tools/run_r207_independent_forge_loader.ps1`
launcher previously recognized older one-feature acceptance modes
only. R539 added a single shared source profile for No Jump Delay
and No Hit Delay but had no supported, SHA-pinned way to stage
and start that profile on the user's actual Windows PC.

R541 adds a distinct, **explicit opt-in**:

```text
-R539TwoNativeModuleTrial
-R539ExpectedJarSha256 <64-digit SHA256 of reviewed Forge 1.8.9 JAR>
```

These flags require `SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS=1`
in the calling PowerShell process. They must be the **only**
acceptance mode, cannot inherit an old R379/R307/... digest,
and require a fresh single-level system TEMP gameDir named
`slinkywinky-r539-independent-forge-<8–80 safe characters>`.
Neither an existing gameDir nor any path inside the user's
normal Minecraft root is accepted.

The expected Forge reobfuscated source JAR SHA is supplied
by the operator and independently compared against the
actual artifact. The existing pinned genuine Mojang 1.8.9
JAR SHA, exact installed Forge metadata, Java8 executable,
JNI DLL presence, asset index, read-only dependency
classpath, native extraction, unique instance staging and
collision checks are all preserved.

The launcher sets the exact dummy username `R539Offline`
and five corresponding opt-in JVM system properties:

```text
-Dslinkywinky.r539UnifiedNativeProfile=true
-Dslinkywinky.r533NaturalJumpTrial=true
-Dslinkywinky.r534NaturalJumpGui=true
-Dslinkywinky.r537NoHitDelayTrial=true
-Dslinkywinky.r538NoHitDelayGui=true
```

No default launcher or normal Minecraft installation gets
those properties. Both native modules start OFF; F10 opens
No Jump Delay, and F9 opens No Hit Delay. The GUI buttons
independently request ON/OFF through their real JNI owners.

## Operator-controlled invocation

The command below is a **template**, not executed by CI or
ChatGPT. Supply paths to the *actual* local installed vanilla/
Forge libraries, Java 8 JDK, reviewed reobfuscated Forge JAR
and the first-party `slinkywinky_jni.dll` directory. Do not
substitute unrelated original binaries.

```powershell
$env:SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS = '1'
$run = 'C:\path\to\slinkywinky\tools\run_r207_independent_forge_loader.ps1'
$root = "$env:APPDATA\.minecraft"
$jdk = 'C:\path\to\jdk8'
$jar = 'C:\path\to\reviewed\forge189-reobf.jar'
$jni = 'C:\path\to\built\Release'
$sha = (Get-FileHash -LiteralPath $jar -Algorithm SHA256).Hash.ToLowerInvariant()
$instance = Join-Path $env:TEMP ('slinkywinky-r539-independent-forge-' + [guid]::NewGuid().ToString('N'))
& $run -MinecraftRoot $root -Java8Home $jdk -ReobfJar $jar -NativeJniDir $jni -InstanceRoot $instance -R539TwoNativeModuleTrial -R539ExpectedJarSha256 $sha -Launch
```

A reviewed artifact SHA must be checked by the operator
against the build's authenticated artifact evidence; using
`Get-FileHash` here provides the actual matching bytes
but does **not** by itself authenticate that the binary is
a correctly reviewed release.

`-Launch` starts the isolated Java 8 JVM. Without it,
the script **stages** a fresh isolated instance and stops
at preflight; it does not delete or overwrite that
directory. Choose another unused unique instance name
for any later invocation.

Expected preflight receipt:

```text
R541_TWO_NATIVE_MODULE_PREFLIGHT_PASS username=R539Offline
R541_NATIVE_CONTROLS=F10_NoJumpDelay,F9_NoHitDelay
```

Actual in-world acceptance still requires user-observed:
both genuine GUI button-to-JNI ACKs, Space-driven
No Jump Delay cooldown clears, primary mouse-driven No
Hit Delay `leftClickCounter=0` readbacks, independent
OFF requests, screen close/world exit and clean module
owner retirement. The presence of preflight and CI
receipts is **not** proof of those physical game events.

## CI safety

`.github/workflows/native-attach.yml` parses the full
PowerShell launcher with the built-in PowerShell AST
parser and verifies the exact R539 opt-in, dummy
identity, SHA, Temp-only collision guards, mode flags
and launch-off boundary. It NEVER invokes the launcher
or starts Minecraft on GitHub Actions.

This is a reproducible isolated acceptance path for
**two** native-integrated module candidates, not an
authenticated original standalone SlinkyWinky client.
The remaining module behavior/priority, original loader,
physical input ownership and all-66-module gameplay
parity are still unverified. Draft PR #5 remains
unmerged.
