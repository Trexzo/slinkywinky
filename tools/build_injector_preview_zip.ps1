# Bundles the already BUILT AND CTEST-VERIFIED Java8/Windows injector.
# Execution is explicit. No networking, Minecraft attach or extraction
# on the user's PC. PowerShell 5.1-compatible artifact and digest audit.
[CmdletBinding()]
param(
    [string]$ReleaseDirectory = (Join-Path $PSScriptRoot '..\build-inject\Release'),
    [string]$OutputDirectory = (Join-Path $PSScriptRoot '..')
)
$ErrorActionPreference = 'Stop'
$root = (Resolve-Path -LiteralPath $ReleaseDirectory).Path
$outRoot = (Resolve-Path -LiteralPath $OutputDirectory).Path
$out = Join-Path $outRoot 'slinkywinky-injectable-x64-preview.zip'
$checksum = "$out.sha256"
# Include the manual original-client control script in the ZIP and
# hash it in the same manifest as the already-built native binaries.
$controlSource=Join-Path $PSScriptRoot 'control_original_no_hurt_cam.ps1'
if(!(Test-Path -LiteralPath $controlSource)){
    throw 'R1232 control source script missing'
}
$controlName='slinkywinky_no_hurt_cam.ps1'
$controlTarget=Join-Path $root $controlName
Copy-Item -LiteralPath $controlSource -Destination $controlTarget -Force
$controlHash=(Get-FileHash -LiteralPath $controlTarget -Algorithm SHA256).Hash.ToLowerInvariant()
$manifest=Join-Path $root 'SHA256SUMS.txt'
$existing=@(Get-Content -LiteralPath $manifest |
    Where-Object { $_ -notmatch '  slinkywinky_no_hurt_cam\.ps1
    'slinkywinky_agent.dll',
    'slinkywinky_instrument.jar',
    'slinkywinky_render_audit.jar',
    'slinkywinky_jni.dll',
    'slinkywinky_hud_preview.exe',
    'slinkywinky_menu_preview.exe',
    'slinkywinky_gl11_menu_preview.exe',
    'attach-classes',
    'SHA256SUMS.txt'
)
foreach ($entry in $entries) {
    if (!(Test-Path -LiteralPath (Join-Path $root $entry))) {
        throw "R1229 missing binary package entry $entry"
    }
}
Push-Location $root
try {
    Compress-Archive -LiteralPath $entries -DestinationPath $out -CompressionLevel Optimal -Force
} finally {
    Pop-Location
}
if (!(Test-Path -LiteralPath $out)) {
    throw 'R1229 standalone ZIP not created'
}
$digest = (Get-FileHash -LiteralPath $out -Algorithm SHA256).Hash.ToLowerInvariant()
"$digest  slinkywinky-injectable-x64-preview.zip" |
    Set-Content -LiteralPath $checksum -Encoding ascii
$verified = (Get-FileHash -LiteralPath $out -Algorithm SHA256).Hash.ToLowerInvariant()
if ($digest -ne $verified) {
    throw 'R1229 archive SHA mismatch'
}
$temporary = if ($env:RUNNER_TEMP) { $env:RUNNER_TEMP } else { [IO.Path]::GetTempPath() }
$unpack = Join-Path $temporary 'r1229-single-zip-check'
if (Test-Path -LiteralPath $unpack) {
    Remove-Item -LiteralPath $unpack -Recurse -Force
}
Expand-Archive -LiteralPath $out -DestinationPath $unpack
foreach ($line in (Get-Content -LiteralPath (Join-Path $unpack 'SHA256SUMS.txt'))) {
    if ($line -notmatch '^([a-f0-9]{64})  (.+)$') {
        throw 'R1229 invalid nested hash manifest'
    }
    $target = Join-Path $unpack $Matches[2]
    if (!(Test-Path -LiteralPath $target)) {
        throw "R1229 missing nested manifest path $target"
    }
    $observed = (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($Matches[1] -ne $observed) {
        throw "R1229 nested artifact SHA mismatch $target"
    }
}
Write-Host "R1229_ONE_ZIP_CHECKED_SHA256=$digest"
Write-Host 'R1229_STANDALONE_INJECTOR_PREVIEW_NOT_66_MODULE_PARITY'
Write-Host 'R1229_PREVIEW_ARCHIVE_READY'
 })
$existing += "$controlHash  $controlName"
$existing | Set-Content -LiteralPath $manifest -Encoding ascii
$entries = @(
    'slinkywinky_no_hurt_cam.ps1',
    'slinkywinky_loader.exe',
    'slinkywinky_agent.dll',
    'slinkywinky_instrument.jar',
    'slinkywinky_render_audit.jar',
    'slinkywinky_jni.dll',
    'slinkywinky_hud_preview.exe',
    'slinkywinky_menu_preview.exe',
    'slinkywinky_gl11_menu_preview.exe',
    'attach-classes',
    'SHA256SUMS.txt'
)
foreach ($entry in $entries) {
    if (!(Test-Path -LiteralPath (Join-Path $root $entry))) {
        throw "R1229 missing binary package entry $entry"
    }
}
Push-Location $root
try {
    Compress-Archive -LiteralPath $entries -DestinationPath $out -CompressionLevel Optimal -Force
} finally {
    Pop-Location
}
if (!(Test-Path -LiteralPath $out)) {
    throw 'R1229 standalone ZIP not created'
}
$digest = (Get-FileHash -LiteralPath $out -Algorithm SHA256).Hash.ToLowerInvariant()
"$digest  slinkywinky-injectable-x64-preview.zip" |
    Set-Content -LiteralPath $checksum -Encoding ascii
$verified = (Get-FileHash -LiteralPath $out -Algorithm SHA256).Hash.ToLowerInvariant()
if ($digest -ne $verified) {
    throw 'R1229 archive SHA mismatch'
}
$temporary = if ($env:RUNNER_TEMP) { $env:RUNNER_TEMP } else { [IO.Path]::GetTempPath() }
$unpack = Join-Path $temporary 'r1229-single-zip-check'
if (Test-Path -LiteralPath $unpack) {
    Remove-Item -LiteralPath $unpack -Recurse -Force
}
Expand-Archive -LiteralPath $out -DestinationPath $unpack
foreach ($line in (Get-Content -LiteralPath (Join-Path $unpack 'SHA256SUMS.txt'))) {
    if ($line -notmatch '^([a-f0-9]{64})  (.+)$') {
        throw 'R1229 invalid nested hash manifest'
    }
    $target = Join-Path $unpack $Matches[2]
    if (!(Test-Path -LiteralPath $target)) {
        throw "R1229 missing nested manifest path $target"
    }
    $observed = (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash.ToLowerInvariant()
    if ($Matches[1] -ne $observed) {
        throw "R1229 nested artifact SHA mismatch $target"
    }
}
Write-Host "R1229_ONE_ZIP_CHECKED_SHA256=$digest"
Write-Host 'R1229_STANDALONE_INJECTOR_PREVIEW_NOT_66_MODULE_PARITY'
Write-Host 'R1229_PREVIEW_ARCHIVE_READY'
