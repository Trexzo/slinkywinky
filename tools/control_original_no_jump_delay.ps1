# Explicit original-vanilla Minecraft 1.8.9 No Jump Delay trial.
# Only runs after the operator chooses a target Minecraft Java8 PID.
# After starting, release F8 once, then press F8 to stop cleanly.
[CmdletBinding()]
param(
    [Parameter(Mandatory=$true)]
    [ValidateRange(1,4294967295)]
    [long]$TargetPid,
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
$flags=@('SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION',
         'SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE')
$old=@{}
foreach($name in $flags){
    $old[$name]=[Environment]::GetEnvironmentVariable($name,'Process')
}
try{
    foreach($name in $flags){
        [Environment]::SetEnvironmentVariable($name,'1','Process')
    }
    & $loader attach $TargetPid $Jdk8Home '--original-no-jump-delay=36000'
    if($LASTEXITCODE -ne 0){
        throw "R1241 rejected original Minecraft attach (exit $LASTEXITCODE)."
    }
    Write-Host 'R1241_ORIGINAL_NO_JUMP_ATTACH_RETURNED; F8 requests original-tick STOP.'
    Write-Host 'Only independently observed original JVM action receipts prove runtime success.'
}finally{
    foreach($name in $flags){
        [Environment]::SetEnvironmentVariable($name,$old[$name],'Process')
    }
}
