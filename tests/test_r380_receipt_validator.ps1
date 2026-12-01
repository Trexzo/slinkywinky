# R380: test the read-only local evidence verifier with disposable fake logs.
# This test DOES NOT launch Minecraft, and its positive fixture is NOT a
# live-game acceptance receipt.
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
$root=Join-Path ([IO.Path]::GetTempPath()) ("slinkywinky-r379-independent-forge-ci-"+$PID)
$verifier=Join-Path $PSScriptRoot '..\tools\verify_r380_no_hurt_cam_receipts.ps1'
if(Test-Path -LiteralPath $root){throw 'R380 test refuses existing TEMP fixture'}
function RequireFail([scriptblock]$action,[string]$reason){
    $rejected=$false
    try { & $action | Out-Null } catch { $rejected=$true }
    if(-not $rejected){throw "R380 invalid receipt accepted: $reason"}
}
try {
    New-Item -ItemType Directory -Path (Join-Path $root 'mods') -Force | Out-Null
    $jar=Join-Path $root 'mods\slinkywinky-preview-r207-reobf.jar'
    [IO.File]::WriteAllText($jar,'R380 verifier-only fake JAR fixture')
    $sha=(Get-FileHash -LiteralPath $jar -Algorithm SHA256).Hash.ToLowerInvariant()
    $meta=Join-Path $root 'R207_INDEPENDENT_FORGE_PREFLIGHT.txt'
    $log=Join-Path $root 'r207-forge-stdout.log'
    [IO.File]::WriteAllText($meta,(@(
        'R207_INDEPENDENT_FORGE_PREFLIGHT_PASS'
        "REOBF_SHA256=$sha"
        'R379_NO_HURT_CAM_RENDER_TRIAL=True'
        'PROFILE=ISOLATED_TEMPORARY'
        'LOGIN=OFFLINE_DUMMY'
    ) -join "`r`n")+"`r`n")
    $good=@(
        '[SlinkyWinkyPreview] R379_NO_HURT_CAM_TEMP_GATE_PASS'
        '[SlinkyWinkyPreview] R379_LOCAL_WORLD_REQUESTED'
        '[SlinkyWinkyPreview] R380_REAL_FORGE_RENDER_START_FIELD_APPLIED'
        '[SlinkyWinkyPreview] R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=10 modulePacketWrites=0'
    ) -join "`r`n"
    [IO.File]::WriteAllText($log,$good)
    $success=@(& $verifier -InstanceRoot $root -ExpectedJarSha256 $sha)
    if(-not($success -contains 'R380_INDEPENDENT_FORGE_REAL_RENDER_FIELD_RESTORE_RECEIPT_PASS')){
        throw 'R380 positive verifier fixture unexpectedly failed'
    }
    Write-Output 'R380_POSITIVE_RECEIPT_PARSER_FIXTURE_PASS'
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 ('0'*64) } 'wrong SHA256'
    [IO.File]::WriteAllText($log,$good.Replace('verifiedEnds=6','verifiedEnds=5'))
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'missing verified renderer END'
    [IO.File]::WriteAllText($log,$good.Replace('restoredValue=10','restoredValue=2147483647'))
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'unrestored sentinel'
    [IO.File]::WriteAllText($log,$good.Replace('R379_LOCAL_WORLD_REQUESTED','R379_LOCAL_WORLD_REQUESTED'+
        "`r`n"+'R379_LOCAL_WORLD_REQUESTED'))
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'duplicate world receipt'
    $swapped=@(
        '[SlinkyWinkyPreview] R379_NO_HURT_CAM_TEMP_GATE_PASS'
        '[SlinkyWinkyPreview] R380_REAL_FORGE_RENDER_START_FIELD_APPLIED'
        '[SlinkyWinkyPreview] R379_LOCAL_WORLD_REQUESTED'
        '[SlinkyWinkyPreview] R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=10 modulePacketWrites=0'
    ) -join "`r`n"
    [IO.File]::WriteAllText($log,$swapped)
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'out-of-order phases'
    [IO.File]::WriteAllText($log,$good+"`r`n"+'R380_NO_HURT_CAM_SOURCE_TRIAL_FAIL failed')
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'explicit render failure'
    [IO.File]::WriteAllText($log,$good)
    [IO.File]::WriteAllText($meta,[IO.File]::ReadAllText($meta).Replace(
        'R379_NO_HURT_CAM_RENDER_TRIAL=True','R379_NO_HURT_CAM_RENDER_TRIAL=False'))
    RequireFail { & $verifier -InstanceRoot $root -ExpectedJarSha256 $sha } 'no explicit opt-in'
    Write-Output 'R380_NEGATIVE_TAMPERED_EVIDENCE_REFUSAL_PASS'
} finally {
    if(Test-Path -LiteralPath $root){Remove-Item -LiteralPath $root -Recurse -Force}
}
