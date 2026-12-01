# R414: CI-only user-space Mesa llvmpipe for the disposable Forge 1.8.9
# title-screen acceptance. Never overwrites system OpenGL, a real player JDK,
# or any installed Minecraft instance. PowerShell 7/Windows hosted CI.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$SourceJavaHome,
    [Parameter(Mandatory=$true)][string]$RunnerScratch
)
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
if ($env:GITHUB_ACTIONS -ne 'true' -or $env:RUNNER_OS -ne 'Windows') {
    throw 'R414 refuses non-Windows-GitHub-CI installation'
}
$base = [System.IO.Path]::GetFullPath($RunnerScratch).TrimEnd('\')
$actualRunner = [System.IO.Path]::GetFullPath($env:RUNNER_TEMP).TrimEnd('\')
if (![string]::Equals($base,$actualRunner,[StringComparison]::OrdinalIgnoreCase)) {
    throw 'R414 refuses scratch directory outside the exact CI runner TEMP'
}
$source = [System.IO.Path]::GetFullPath($SourceJavaHome).TrimEnd('\')
if (!(Test-Path -LiteralPath (Join-Path $source 'bin\java.exe'))) {
    throw 'R414 explicit Java 8 source absent'
}
$staged = Join-Path $base 'r414-disposable-java8-mesa'
$archive = Join-Path $base 'r414-mesa-26.3.1-msvc.7z'
$unpacked = Join-Path $base 'r414-mesa-unpacked'
foreach ($target in @($staged,$archive,$unpacked)) {
    if (Test-Path -LiteralPath $target) {
        throw ('R414 refuses pre-existing staging path: '+$target)
    }
}
# Independently published digest for the exact release asset.
# No mutable tags, mirrors, installer executables or global deployment.
$uri = 'https://github.com/pal1000/mesa-dist-win/releases/download/26.3.1/mesa3d-26.3.1-release-msvc.7z'
$expected = '64e84cf13d67dd354640bf443ed0445e6a83afd06a5729f0750b3744d633b3f1'
Write-Host 'R414_MESA_PINNED_ASSET_DOWNLOAD_START version=26.3.1'
& curl.exe --fail --location --silent --show-error --retry 3 --connect-timeout 30 `
    --output $archive --url $uri
if ($LASTEXITCODE -ne 0 -or !(Test-Path -LiteralPath $archive)) {
    throw 'R414 pinned Mesa asset download failed'
}
$found = (Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash.ToLowerInvariant()
if ($found -ne $expected) {
    throw ('R414 Mesa SHA256 mismatch expected='+$expected+' found='+$found)
}
Write-Host ('R414_MESA_PINNED_SHA256_PASS '+$found)
$sevenZipCommand = Get-Command '7z.exe' -ErrorAction SilentlyContinue
$sevenZip = if ($null -ne $sevenZipCommand) {
    $sevenZipCommand.Source
} else {
    'C:\Program Files\7-Zip\7z.exe'
}
if (!(Test-Path -LiteralPath $sevenZip)) {
    throw 'R414 required 7-Zip extraction tool unavailable'
}
New-Item -ItemType Directory -Path $unpacked -Force | Out-Null
& $sevenZip x $archive ('-o'+$unpacked) -y | Out-Null
if ($LASTEXITCODE -ne 0) {throw 'R414 Mesa 7z extraction failed'}
$mesaDll = Join-Path $unpacked 'x64'
foreach ($dll in @('opengl32.dll','libgallium_wgl.dll')) {
    if (!(Test-Path -LiteralPath (Join-Path $mesaDll $dll))) {
        throw ('R414 pinned x64 Mesa package missing '+$dll)
    }
}
# Copy the *runner-provided* Java 8 into isolated scratch. Mesa is loaded
# from the per-process java.exe directory, before System32's OpenGL 1.1.
# No privileged driver deployment, PATH injection into unrelated processes,
# or modifications to the original JAVA_HOME occur.
Copy-Item -LiteralPath $source -Destination $staged -Recurse -Force
$bin = Join-Path $staged 'bin'
if (!(Test-Path -LiteralPath (Join-Path $bin 'java.exe'))) {
    throw 'R414 staged Java 8 missing java.exe'
}
Get-ChildItem -LiteralPath $mesaDll -File -Filter '*.dll' |
    ForEach-Object {
        Copy-Item -LiteralPath $_.FullName -Destination $bin -Force
    }
if (!(Test-Path -LiteralPath (Join-Path $bin 'opengl32.dll'))) {
    throw 'R414 staged process-local OpenGL DLL absent'
}
$env:JAVA_HOME = $staged
$env:PATH = $bin + ';' + $env:PATH
$env:GALLIUM_DRIVER = 'llvmpipe'
$env:LIBGL_ALWAYS_SOFTWARE = 'true'
$env:JAVA_TOOL_OPTIONS = '-Dorg.lwjgl.opengl.Display.allowSoftwareOpenGL=true'
Write-Host 'R414_ISOLATED_JDK8_MESA_LLVMPIPE_READY'
Write-Host 'R414_GDI_GENERIC_SYSTEM32_UNCHANGED=true'
