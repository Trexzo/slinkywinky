# Explicit original-vanilla Minecraft 1.8.9 No Jump Delay trial.
# Only runs after the operator chooses a target Minecraft Java8 PID.
# After starting, release F8 once, then press F8 to stop cleanly.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)]
    [ValidateRange(1,4294967295)]
    [long]$TargetPid,
    [switch]$WithSprint,
    [switch]$HotkeyController,
    [switch]$NativeOwner,
    [string]$Jdk8Home=$env:JAVA8_HOME
)
$ErrorActionPreference='Stop'
if([string]::IsNullOrWhiteSpace($Jdk8Home)){
    throw 'Provide -Jdk8Home or set JAVA8_HOME to the complete JDK 8.'
}
$java=Join-Path $Jdk8Home 'bin\java.exe'
$tools=Join-Path $Jdk8Home 'lib\tools.jar'
if(!(Test-Path -LiteralPath $java) -or !(Test-Path -LiteralPath $tools)){
    throw 'Java 8 JDK including tools.jar is required.'
}
$loader=Join-Path $PSScriptRoot 'slinkywinky_loader.exe'
if(!(Test-Path -LiteralPath $loader)){
    throw 'Slinkywinky native Windows loader not found.'
}
if($WithSprint -and $HotkeyController){
    throw 'Select only one of -WithSprint or -HotkeyController.'
}
if($NativeOwner -and !$HotkeyController){
    throw '-NativeOwner requires -HotkeyController.'
}
if($NativeOwner -and !(Test-Path -LiteralPath
        (Join-Path $PSScriptRoot 'slinkywinky_jni.dll') -PathType Leaf)){
    throw 'Native module controller requires adjacent slinkywinky_jni.dll.'
}
$flags=@('SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION',
         'SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE',
         'SLINKYWINKY_ORIGINAL_SPRINT_ACTION',
         'SLINKYWINKY_ORIGINAL_CONTROLLER',
         'SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE')
$old=@{}
foreach($name in $flags){
    $old[$name]=[Environment]::GetEnvironmentVariable($name,'Process')
}
try{
    foreach($name in $flags[0..1]){
        [Environment]::SetEnvironmentVariable($name,'1','Process')
    }
    $option='--original-no-jump-delay=36000'
    if($WithSprint -or $HotkeyController){
        [Environment]::SetEnvironmentVariable(
            'SLINKYWINKY_ORIGINAL_SPRINT_ACTION','1','Process')
        $option='--original-no-jump-and-sprint=36000'
    }
    if($HotkeyController){
        [Environment]::SetEnvironmentVariable(
            'SLINKYWINKY_ORIGINAL_CONTROLLER','1','Process')
        $option='--original-module-hotkeys=36000'
    }
    if($NativeOwner){
        # Setting a variable here does not change an already running game.
        # The target JVM must have inherited this gate at Minecraft launch.
        [Environment]::SetEnvironmentVariable(
            'SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE','1','Process')
        $option='--original-module-hotkeys-native=36000'
        Write-Warning 'R1271 requires SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE=1 in the Minecraft JVM environment BEFORE Minecraft starts.'
    }
    & $loader attach $TargetPid $Jdk8Home $option
    if($LASTEXITCODE -ne 0){
        throw "R1241 rejected original Minecraft attach (exit $LASTEXITCODE)."
    }
    if($NativeOwner){
        Write-Host 'R1271_NATIVE_CONTROLLER_ATTACH_RETURNED: original source -> real C++ owner; target-JVM consent, native ACK and runtime acceptance must be verified separately.'
    }elseif($HotkeyController){
        Write-Host 'R1260_MODULE_CONTROLLER_ATTACH_RETURNED: F7 toggles Jump, F9 toggles Sprint, F8 stops. Both initially OFF.'
    }elseif($WithSprint){
        Write-Host 'R1250_COMBINED_ATTACH_RETURNED: one original tick; F8 stops BOTH.'
    }else{
        Write-Host 'R1241_ORIGINAL_NO_JUMP_ATTACH_RETURNED; F8 requests original-tick STOP.'
    }
    Write-Host 'Only independently observed original JVM action receipts prove runtime success.'
}finally{
    foreach($name in $flags){
        [Environment]::SetEnvironmentVariable($name,$old[$name],'Process')
    }
}
