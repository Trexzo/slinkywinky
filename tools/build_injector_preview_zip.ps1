# R1242: reproducible single ZIP for already-built-and-CTEST-verified
# Windows Java8 injector. Never runs Minecraft or attaches to a process.
[CmdletBinding()]
param(
    [string]$ReleaseDirectory = (Join-Path $PSScriptRoot '..\build-inject\Release'),
    [string]$OutputDirectory = (Join-Path $PSScriptRoot '..')
)
$ErrorActionPreference='Stop'
$root=(Resolve-Path -LiteralPath $ReleaseDirectory).Path
$outRoot=(Resolve-Path -LiteralPath $OutputDirectory).Path
$archive=Join-Path $outRoot 'slinkywinky-injectable-x64-preview.zip'
$archiveHash="$archive.sha256"
$manifest=Join-Path $root 'SHA256SUMS.txt'
if(!(Test-Path -LiteralPath $manifest)) {
    throw 'R1242 missing verified native SHA256SUMS.txt'
}
$scripts=@(
    @{Source='control_original_no_hurt_cam.ps1';Name='slinkywinky_no_hurt_cam.ps1'},
    @{Source='control_original_no_jump_delay.ps1';Name='slinkywinky_no_jump_delay.ps1'}
)
$existing=@(Get-Content -LiteralPath $manifest | Where-Object {
    $_ -notmatch '  slinkywinky_no_hurt_cam\.ps1$' -and
    $_ -notmatch '  slinkywinky_no_jump_delay\.ps1$'
})
foreach($item in $scripts) {
    $source=Join-Path $PSScriptRoot $item.Source
    $dest=Join-Path $root $item.Name
    if(!(Test-Path -LiteralPath $source)){
        throw "R1242 missing control source $($item.Source)"
    }
    Copy-Item -LiteralPath $source -Destination $dest -Force
    $sha=(Get-FileHash -LiteralPath $dest -Algorithm SHA256).Hash.ToLowerInvariant()
    $existing+=("$sha  $($item.Name)")
}
$existing | Set-Content -LiteralPath $manifest -Encoding ascii
$items=@(
    'slinkywinky_loader.exe',
    'slinkywinky_agent.dll',
    'slinkywinky_instrument.jar',
    'slinkywinky_render_audit.jar',
    'slinkywinky_jni.dll',
    'slinkywinky_hud_preview.exe',
    'slinkywinky_menu_preview.exe',
    'slinkywinky_gl11_menu_preview.exe',
    'attach-classes',
    'slinkywinky_no_hurt_cam.ps1',
    'slinkywinky_no_jump_delay.ps1',
    'SHA256SUMS.txt'
)
foreach($item in $items) {
    if(!(Test-Path -LiteralPath (Join-Path $root $item))){
        throw "R1242 missing ZIP entry $item"
    }
}
Push-Location $root
try {
    Compress-Archive -LiteralPath $items -DestinationPath $archive -CompressionLevel Optimal -Force
}finally {
    Pop-Location
}
if(!(Test-Path -LiteralPath $archive)) {
    throw 'R1242 ZIP creation failed'
}
$shaZip=(Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash.ToLowerInvariant()
("$shaZip  slinkywinky-injectable-x64-preview.zip") |
    Set-Content -LiteralPath $archiveHash -Encoding ascii
$tmpRoot=if($env:RUNNER_TEMP){$env:RUNNER_TEMP}else{[IO.Path]::GetTempPath()}
$expanded=Join-Path $tmpRoot 'r1242-one-zip-verify'
if(Test-Path -LiteralPath $expanded){
    Remove-Item -LiteralPath $expanded -Recurse -Force
}
Expand-Archive -LiteralPath $archive -DestinationPath $expanded
$unpackedManifest=Join-Path $expanded 'SHA256SUMS.txt'
if(!(Test-Path -LiteralPath $unpackedManifest)){
    throw 'R1242 embedded SHA manifest missing'
}
$checked=0
foreach($line in (Get-Content -LiteralPath $unpackedManifest)){
    if($line -notmatch '^([a-f0-9]{64})  (.+)$'){
        throw "R1242 malformed manifest line $line"
    }
    $expected=$Matches[1]
    $relative=$Matches[2]
    if($relative -match '(^[\\/]|\.\.|:)'){
        throw "R1242 unsafe manifest path $relative"
    }
    $file=Join-Path $expanded $relative
    if(!(Test-Path -LiteralPath $file)){
        throw "R1242 manifest entry absent $relative"
    }
    $actual=(Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash.ToLowerInvariant()
    if($actual -ne $expected){
        throw "R1242 nested artifact SHA mismatch $relative"
    }
    ++$checked
}
if($checked -lt 11) {
    throw 'R1242 incomplete manifest; expected original loader, agent, JNI and controls'
}
$actualZip=(Get-FileHash -LiteralPath $archive -Algorithm SHA256).Hash.ToLowerInvariant()
if($actualZip -ne $shaZip){throw 'R1242 one-ZIP SHA mismatch'}
Write-Host "R1242_ONE_ZIP_VERIFIED_SHA256=$shaZip files=$checked"
Write-Host 'R1242_INJECTOR_PREVIEW_ONLY originalRuntime=UNVERIFIED modules66=INCOMPLETE'
