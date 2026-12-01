# R405: explicit, owner-local acceptance ONLY. It does not attach to an
# existing Minecraft process, access a user profile game directory, or
# install files in an original client. PowerShell 5.1 compatible.
[CmdletBinding()]
param(
    [string]$ProjectRoot = (Get-Location).Path,
    [string]$GradleCommand = 'gradle'
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
$root = [System.IO.Path]::GetFullPath($ProjectRoot)
$forge = Join-Path $root 'experimental\forge_gui189'
$javaSource = Join-Path $root 'java\dev\slinkywinky\SprintObservationProbe.java'
if (!(Test-Path -LiteralPath (Join-Path $root 'CMakeLists.txt'))) {
    throw 'R405 source root must contain CMakeLists.txt'
}
if (!(Test-Path -LiteralPath (Join-Path $forge 'build.gradle')) -or
    !(Test-Path -LiteralPath $javaSource)) {
    throw 'R405 exact Java8 Forge source or first-party native bridge absent'
}
if (![string]::IsNullOrWhiteSpace($env:JAVA_HOME)) {
    $javaExe = Join-Path $env:JAVA_HOME 'bin\java.exe'
} else {
    throw 'R405 requires explicit JAVA_HOME pointing to JDK 8'
}
if (!(Test-Path -LiteralPath $javaExe)) {
    throw 'R405 JDK 8 java.exe was not found'
}
$javaVersionText = (& $javaExe -version 2>&1 | Out-String)
if ($LASTEXITCODE -ne 0 -or $javaVersionText -notmatch 'version "1[.]8[.]') {
    throw 'R405 must run against Java 8 exactly (not Java 17/21)'
}
$gradleInfo = (& $GradleCommand --version 2>&1 | Out-String)
if ($LASTEXITCODE -ne 0 -or $gradleInfo -notmatch 'Gradle 2[.]14[.]1') {
    throw 'R405 requires the existing ForgeGradle-compatible Gradle 2.14.1'
}
$build = Join-Path $root 'build-r405-owner'
Write-Output 'R405_BUILD_NATIVE_START'
& cmake -S $root -B $build -A x64 -DSLINKYWINKY_BUILD_JNI=ON
if ($LASTEXITCODE -ne 0) { throw 'R405 native configure failed' }
& cmake --build $build --config Release --parallel 2 --target slinkywinky_jni slinkywinky_r405_four_gui_overlay
if ($LASTEXITCODE -ne 0) { throw 'R405 native DLL build failed' }
$dllDir = Join-Path $build 'Release'
foreach ($file in @('slinkywinky_jni.dll','slinkywinky_r405_four_gui_overlay.dll')) {
    if (!(Test-Path -LiteralPath (Join-Path $dllDir $file))) {
        throw ('R405 required native DLL absent: ' + $file)
    }
}
# ForgeGradle only receives an isolated, uniquely named TEMP directory.
# Never reuse the original .minecraft, and retain the test evidence.
$id = (Get-Date -Format 'yyyyMMdd-HHmmss') + '-' +
    ([guid]::NewGuid().ToString('N').Substring(0,8))
$gameDir = Join-Path $env:TEMP ('slinkywinky-r212-gui-r405-' + $id)
New-Item -ItemType Directory -Path $gameDir -Force | Out-Null
$env:SLINKYWINKY_R401_FOUR_GUI_AUTO_TEST = '1'
$env:SLINKYWINKY_R405_FOUR_GL11_TEST = '1'
$env:SLINKYWINKY_R213_NATIVE_TEST = '1'
$env:SLINKYWINKY_R212_GUI_GAME_DIR = $gameDir
$env:SLINKYWINKY_R213_PR2_JAVA_SOURCE = Join-Path $root 'java'
$env:SLINKYWINKY_R213_PR2_JNI_DIR = $dllDir
$env:SLINKYWINKY_R405_FOUR_GL11_JNI_DIR = $dllDir
$log = Join-Path $build ('R405-Isolated-' + $id + '.log')
Write-Output ('R405_ISOLATED_GAME_DIR=' + $gameDir)
Write-Output ('R405_BUILD_SHA256=' +
    (Get-FileHash -LiteralPath (Join-Path $dllDir 'slinkywinky_r405_four_gui_overlay.dll') -Algorithm SHA256).Hash)
Write-Output 'R405_REAL_FORGE_189_TEST_START'
# The test client runs in the foreground and exits itself only after
# four paired source-owned enable operations, four disables and GUI restore.
& $GradleCommand --no-daemon -p $forge runClient --stacktrace *>&1 |
    Tee-Object -FilePath $log
if ($LASTEXITCODE -ne 0) {
    throw ('R405 Forge test run failed. See ' + $log)
}
# R410: use the same strict, 8-request, source-shaped real Forge trace
# validator as CI. Two success strings alone cannot prove click ordering,
# canonical identities, requested-state transitions or complete cleanup.
$verifier = Join-Path $root 'tests\verify_r409_real_forge_four_gl11.py'
if (!(Test-Path -LiteralPath $verifier)) {
    throw 'R410 local acceptance parser missing'
}
& python -B $verifier --selftest
if ($LASTEXITCODE -ne 0) { throw 'R410 parser negative controls failed' }
& python -B $verifier --log $log
if ($LASTEXITCODE -ne 0) {
    throw ('R410 actual GUI source-owner proof rejected. See ' + $log)
}
Write-Output ('R410_ISOLATED_ACTUAL_FORGE189_GL11_E2E_PASS log=' + $log)
