# R380: verify real singleplayer Forge render-field receipts from a staged
# isolated R379 run. Read-only; does not launch/stop any Java process.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)][string]$InstanceRoot,
    [Parameter(Mandatory=$true)][string]$ExpectedJarSha256
)
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
if($ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$'){
    throw 'R380 requires the reviewed reobfuscated Forge JAR SHA256'
}
$expected=$ExpectedJarSha256.ToLowerInvariant()
$root=(Resolve-Path -LiteralPath $InstanceRoot -ErrorAction Stop).Path
$temp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd('\')
$name=[IO.Path]::GetFileName($root.TrimEnd('\'))
$parent=[IO.Directory]::GetParent($root)
if($null -eq $parent -or
   -not $parent.FullName.TrimEnd('\').Equals($temp,[StringComparison]::OrdinalIgnoreCase) -or
   $name -cnotmatch '^slinkywinky-r379-independent-forge-[A-Za-z0-9._-]+$'){
    throw 'R380 only accepts a fresh R379 test directory directly under TEMP'
}
$preflight=Join-Path $root 'R207_INDEPENDENT_FORGE_PREFLIGHT.txt'
$staged=Join-Path $root 'mods\slinkywinky-preview-r207-reobf.jar'
$log=Join-Path $root 'r207-forge-stdout.log'
foreach($file in @($preflight,$staged,$log)){
    if(-not(Test-Path -LiteralPath $file -PathType Leaf)){
        throw "R380 required isolated test evidence missing: $file"
    }
}
$meta=[IO.File]::ReadAllText($preflight)
$expectedLine="REOBF_SHA256=$expected"
if($meta.IndexOf($expectedLine,[StringComparison]::OrdinalIgnoreCase) -lt 0 -or
   $meta -notmatch '(?m)^R379_NO_HURT_CAM_RENDER_TRIAL=True\s*$' -or
   $meta -notmatch '(?m)^PROFILE=ISOLATED_TEMPORARY\s*$' -or
   $meta -notmatch '(?m)^LOGIN=OFFLINE_DUMMY\s*$'){
    throw 'R380 preflight was not an exact R379 offline dummy trial'
}
$sha=(Get-FileHash -LiteralPath $staged -Algorithm SHA256).Hash.ToLowerInvariant()
if($sha -ne $expected) {
    throw 'R380 staged Forge JAR SHA256 does not match reviewed input'
}
$source=[IO.File]::ReadAllText($log)
if($source.Contains('R380_NO_HURT_CAM_SOURCE_TRIAL_FAIL') -or
   $source.Contains('R379_NO_HURT_CAM_SOURCE_TRIAL_FAIL')){
    throw 'R380 trial logged a render owner or restoration failure'
}
$markers=@(
    'R379_NO_HURT_CAM_TEMP_GATE_PASS',
    'R379_LOCAL_WORLD_REQUESTED',
    'R380_REAL_FORGE_RENDER_START_FIELD_APPLIED',
    'R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS'
)
$previous=-1
foreach($marker in $markers) {
    $pattern=[regex]::Escape($marker)
    $found=[regex]::Matches($source,$pattern)
    if($found.Count -ne 1 -or $found[0].Index -le $previous) {
        throw "R380 missing, duplicate or out-of-order independent receipt: $marker"
    }
    $previous=$found[0].Index
}
$receipt='R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=([0-9]+) modulePacketWrites=0'
$match=[regex]::Match($source,$receipt)
if(-not $match.Success) {
    throw 'R380 did not verify six renderer END fields and final restoration'
}
$value=[int64]$match.Groups[1].Value
if($value -lt 0 -or $value -ge [int32]::MaxValue) {
    throw 'R380 reported an invalid restored maxHurtTime'
}
Write-Output 'R380_INDEPENDENT_FORGE_REAL_RENDER_FIELD_RESTORE_RECEIPT_PASS'
Write-Output "JAR_SHA256=$expected"
Write-Output 'RENDER_STARTS=6'
Write-Output 'RENDER_END_FIELD_READBACKS=6'
Write-Output "RESTORED_FIELD=$value"
Write-Output 'MODULE_PACKET_WRITES=0'
Write-Output 'SCOPE=ISOLATED_INTEGRATED_SERVER_ONLY'
Write-Output 'ORIGINAL_INJECTED_CLIENT=NOT_TESTED'
