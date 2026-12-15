# Manual, explicit control of the original Minecraft 1.8.9
# No Hurt Cam renderer session.  Runs ONLY when invoked by the operator.
# This is an experimental reconstructed module, not a 66-module release.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)]
    [ValidateSet('start','stop')]
    [string]$Action,
    [Parameter(Mandatory=$true)]
    [ValidateRange(1,4294967295)]
    [long]$TargetPid,
    [string]$Jdk8Home=$env:JAVA8_HOME
)
$ErrorActionPreference='Stop'
if([string]::IsNullOrWhiteSpace($Jdk8Home)){
    throw "Specify -Jdk8Home or set JAVA8_HOME to the complete JDK 8 directory."
}
$java=Join-Path $Jdk8Home 'bin\java.exe'
$tools=Join-Path $Jdk8Home 'lib\tools.jar'
if(!(Test-Path -LiteralPath $java) -or !(Test-Path -LiteralPath $tools)){
    throw "JDK 8 is required, including lib\tools.jar."
}
$loader=Join-Path $PSScriptRoot 'slinkywinky_loader.exe'
if(!(Test-Path -LiteralPath $loader)){
    throw 'Missing slinkywinky_loader.exe next to this script.'
}
$option=if($Action -eq 'start'){
    '--no-hurt-cam-render-action=36000'
}else{
    '--no-hurt-cam-render-stop'
}
$names=@(
    'SLINKYWINKY_NO_HURT_CAM_LONG_SESSION',
    'SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL',
    'SLINKYWINKY_NO_HURT_CAM_CANARY',
    'SLINKYWINKY_RENDER_PREFLIGHT',
    'SLINKYWINKY_RENDER_CALLBACK'
)
$previous=@{}
foreach($name in $names){
    $previous[$name]=[Environment]::GetEnvironmentVariable($name,'Process')
}
try{
    if($Action -eq 'start'){
        foreach($name in $names){
            [Environment]::SetEnvironmentVariable($name,'1','Process')
        }
    }
    & $loader attach $TargetPid $Jdk8Home $option
    $code=$LASTEXITCODE
    if($code -ne 0){
        throw "Slinkywinky loader rejected $Action for PID $TargetPid (exit $code)."
    }
    if($Action -eq 'start'){
        Write-Host 'R1232_ACTION_ATTACH_RETURNED: press F7 AFTER releasing it once to request STOP.'
        Write-Host 'Original in-game activation requires target-JVM evidence; Attach return is not gameplay confirmation.'
    }else{
        Write-Host 'R1232_STOP_REQUESTED: await original render-owner restoration receipt in target JVM.'
    }
}finally{
    foreach($name in $names){
        [Environment]::SetEnvironmentVariable($name,$previous[$name],'Process')
    }
}
