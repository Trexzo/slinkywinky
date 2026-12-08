# R207: launch a reobfuscated first-party Forge 1.8.9 preview JAR in
# a new isolated game directory. No credential, save, or mod copying.
[CmdletBinding()]
param(
 [Parameter(Mandatory=$true)][string]$MinecraftRoot,
 [Parameter(Mandatory=$true)][string]$Java8Home,
 [Parameter(Mandatory=$true)][string]$ReobfJar,
 [Parameter(Mandatory=$true)][string]$NativeJniDir,
 [Parameter(Mandatory=$true)][string]$InstanceRoot,
 [switch]$Launch,
 [switch]$R208LocalWorldTest,
 [switch]$R209PlayerTickTest,
 [switch]$R213LocalActionAcceptance,
 [switch]$R214LocalNoSlowAcceptance,
 [switch]$R215VanillaInputTest,
 [switch]$R216DisplacementTest,
 [switch]$R217ItemCategoriesTest,
 [switch]$R224LocalStrafeReadOnlyTest,
 [switch]$R289RosterWorldTest,
 [switch]$R302EspWorldTest,
 [string]$R302ExpectedJarSha256,
 [switch]$R303ChestRenderTest,
 [string]$R303ExpectedJarSha256,
 [switch]$R304EntityRenderTest,
 [string]$R304ExpectedJarSha256,
 [switch]$R305SourcePhaseTest,
 [string]$R305ExpectedJarSha256,
 [switch]$R306PlayerScreenTest,
 [string]$R306ExpectedJarSha256,
 [switch]$R307SourceScreenTest,
 [string]$R307ExpectedJarSha256,
 [switch]$R379NoHurtCamTrial,
 [string]$R379ExpectedJarSha256,
 [switch]$R539TwoNativeModuleTrial,
 [string]$R539ExpectedJarSha256,
 [switch]$R546TripleNativeModuleTrial,
 [string]$R546ExpectedJarSha256
)
Set-StrictMode -Version Latest
$ErrorActionPreference='Stop'
# R550: separate triple-module native action approval.
if($R546TripleNativeModuleTrial) {
  if($R546ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R539TwoNativeModuleTrial -or $R539ExpectedJarSha256) {
    throw 'R550 requires independently reviewed three-module JAR digest'
  }
  if($env:SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS -ne '1' -or
     $env:SLINKYWINKY_R546_THREE_NATIVE_ACTIONS -ne '1') {
    throw 'R550 both independent local-action consents are required'
  }
  if($R379NoHurtCamTrial -or $R307SourceScreenTest -or
     $R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R224LocalStrafeReadOnlyTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R379ExpectedJarSha256 -or $R307ExpectedJarSha256 -or
     $R306ExpectedJarSha256 -or $R305ExpectedJarSha256 -or
     $R304ExpectedJarSha256 -or $R303ExpectedJarSha256 -or
     $R302ExpectedJarSha256) {
    throw 'R550 three native module trial must be the ONLY acceptance mode'
  }
}elseif($R546ExpectedJarSha256) {
  throw 'R550 triple digest cannot override unrelated test mode'
}
# R541: R539 is a NEW isolated dual-module profile, not a bypass for
# older pinned single-feature modes. Source JAR SHA is supplied
# explicitly and verified against the actual staged artifact.
if($R539TwoNativeModuleTrial) {
  if($R539ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$') {
    throw 'R541 requires exact reviewed R539 reobfuscated Forge JAR SHA256'
  }
  if($env:SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS -ne '1') {
    throw 'R541 independent two-module local-action consent missing'
  }
  if($R379NoHurtCamTrial -or $R307SourceScreenTest -or
     $R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R224LocalStrafeReadOnlyTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R379ExpectedJarSha256 -or $R307ExpectedJarSha256 -or
     $R306ExpectedJarSha256 -or $R305ExpectedJarSha256 -or
     $R304ExpectedJarSha256 -or $R303ExpectedJarSha256 -or
     $R302ExpectedJarSha256) {
    throw 'R541 dual native module trial must be the ONLY acceptance mode'
  }
}elseif($R539ExpectedJarSha256) {
  throw 'R541 expected JAR SHA cannot override an unrelated mode'
}
# R379 is a separate SHA-pinned, source-authenticated local-world mode.
if($R379NoHurtCamTrial) {
  if($R379ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$') {
    throw 'R379 requires exact 64-character artifact SHA256'
  }
  if($R307SourceScreenTest -or $R306PlayerScreenTest -or
     $R305SourcePhaseTest -or $R304EntityRenderTest -or
     $R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R224LocalStrafeReadOnlyTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R302ExpectedJarSha256 -or
     $R303ExpectedJarSha256 -or $R304ExpectedJarSha256 -or
     $R305ExpectedJarSha256 -or $R306ExpectedJarSha256 -or
     $R307ExpectedJarSha256) {
    throw 'R379 must be the only source-recovery acceptance mode'
  }
} elseif($R379ExpectedJarSha256) {
  throw 'R379 JAR SHA256 may only be supplied with its test switch'
}
if($R307SourceScreenTest){
  if($R307ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R307ExpectedJarSha256.ToLowerInvariant() -ne 'f9a2e95fe689b2f59bd964935abaf1275cf1258773e16cd2cb472aa8625bf0c7')
    {throw 'R307 requires the exact reviewed Forge JAR SHA256'}
  if($R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R307 must be the only selected isolated test mode'}
}elseif($R307ExpectedJarSha256)
  {throw 'R307 SHA256 cannot override other test modes'}
if($R306PlayerScreenTest){
  if($R306ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R306ExpectedJarSha256.ToLowerInvariant() -ne '0e61015ff788f21280d87213b6cf743489de2f4b9ee35f422922c1913b676c34')
    {throw 'R306 requires the exact independently verified Forge JAR SHA256'}
  if($R305SourcePhaseTest -or $R304EntityRenderTest -or
     $R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R224LocalStrafeReadOnlyTest)
    {throw 'R306 must be the only selected TEMP acceptance mode'}
}elseif($R306ExpectedJarSha256)
  {throw 'R306 digest cannot override another mode'}
if($R305SourcePhaseTest){
  if($R305ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R305ExpectedJarSha256.ToLowerInvariant() -ne '05e6f837f7ba2c953f1e2974bca364f63348e1bd32b8b084cb1c1664ac60aa0b')
    {throw 'R305 requires exact reviewed Forge preview JAR SHA256'}
  if($R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R305 source-phase acceptance must be isolated'}
}elseif($R305ExpectedJarSha256)
  {throw 'R305 digest cannot override earlier test modes'}
if($R304EntityRenderTest){
  if($R304ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R304ExpectedJarSha256.ToLowerInvariant() -ne '03cd60d6afaf031c7b7a83d81bac0b820b95b37eb2f32861460696a700f5ae38')
    {throw 'R304 requires the exact SHA-pinned Forge preview JAR'}
  if($R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R304 must be the only isolated test mode'}
}elseif($R304ExpectedJarSha256)
  {throw 'R304 SHA256 cannot override earlier test modes'}
if($R303ChestRenderTest){
  if($R303ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R303ExpectedJarSha256.ToLowerInvariant() -ne 'b289870834ec50fc290955427304d4aea6114b925949da6a9e0670d97ec9ff48')
    {throw 'R303 requires the exact reviewed GitHub Forge preview SHA256'}
  if($R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R303 must be the only selected isolated test'}
}elseif($R303ExpectedJarSha256)
  {throw 'R303 expected digest may not override another test'}
if($R302EspWorldTest){
  if($R302ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R302ExpectedJarSha256.ToLowerInvariant() -ne 'b4967fb970e2f369179b8268add1be5a80a8fcd7bba79d69659597213355ebe5')
    {throw 'R302 requires the exact SHA-pinned GitHub Forge artifact'}
  if($R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest -or
     $R289RosterWorldTest)
    {throw 'R302 must be the only selected test mode'}
}elseif($R302ExpectedJarSha256)
  {throw 'R302 JAR SHA cannot override older SHA-pinned test modes'}
if($R224LocalStrafeReadOnlyTest -and
   ($R208LocalWorldTest -or $R209PlayerTickTest -or
    $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
    $R215VanillaInputTest -or $R216DisplacementTest -or
    $R217ItemCategoriesTest -or $R289RosterWorldTest)){
  throw 'R224 read-only native Strafe must be the ONLY selected test mode'
}
if($R289RosterWorldTest -and
   ($R208LocalWorldTest -or $R209PlayerTickTest -or
    $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
    $R215VanillaInputTest -or $R216DisplacementTest -or
    $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)) {
  throw 'R289 real roster test must be the ONLY selected mode'
}
$expectedJar=if($R546TripleNativeModuleTrial){
  $R546ExpectedJarSha256.ToLowerInvariant()
}elseif($R539TwoNativeModuleTrial){
  $R539ExpectedJarSha256.ToLowerInvariant()
}elseif($R379NoHurtCamTrial){
  $R379ExpectedJarSha256.ToLowerInvariant()
}elseif($R307SourceScreenTest){
  'f9a2e95fe689b2f59bd964935abaf1275cf1258773e16cd2cb472aa8625bf0c7'
}elseif($R306PlayerScreenTest){
  '0e61015ff788f21280d87213b6cf743489de2f4b9ee35f422922c1913b676c34'
}elseif($R305SourcePhaseTest){
  '05e6f837f7ba2c953f1e2974bca364f63348e1bd32b8b084cb1c1664ac60aa0b'
}elseif($R304EntityRenderTest){
  '03cd60d6afaf031c7b7a83d81bac0b820b95b37eb2f32861460696a700f5ae38'
}elseif($R303ChestRenderTest){
  'b289870834ec50fc290955427304d4aea6114b925949da6a9e0670d97ec9ff48'
}elseif($R302EspWorldTest){
  'b4967fb970e2f369179b8268add1be5a80a8fcd7bba79d69659597213355ebe5'
}elseif($R289RosterWorldTest){
  '37ed0d9ec4319ae7ffeefce19787394d6de1d75214c27f063b85c461ea62a807'
}elseif($R224LocalStrafeReadOnlyTest){
  'ba8759cec99148cf14b31ad4e4b2c7ec06abe387a9730e3a0bb8586d60b2d345'
}elseif($R217ItemCategoriesTest){
  '8f03d30da031aeb21d72eb0dbc5cd337b09aadfdc673988101bb64a28b29bcff'
}elseif($R216DisplacementTest){
  'a4ef40b697019fdc209e31ee7b6e6453eb6326e952add4533033d05ad70ae08d'
}elseif($R215VanillaInputTest){
  '6620805e5f26438560e72a2f96280ca95f3d351323edde385ede37ed9b5e3915'
}elseif($R214LocalNoSlowAcceptance){
  'aa7bb470c3c5996ed08fa16d8962abe4aed0e8ae3ca07c5909351904452d78d8'
}elseif($R213LocalActionAcceptance){
  '45cfc71bd182c05393f79b718e5a7c330cf23ad2bdb137df69586c9921774bd2'
}elseif($R209PlayerTickTest){
  '27b7f8e707f90b3e4a5f5d56a7d7aa1e02aab55829c46fad494eb8b3771f8de2'
}elseif($R208LocalWorldTest){
  '5084bfce416abc8527f7e0e61f104378e104496e0eee40d6828a2b37970a5c0f'
}else{
  'f331bb3367236b15846288b3afb3c4d054d0e1b5bab941290e78dff121769e87'
}
$offlineUsername=if($R539TwoNativeModuleTrial -or $R546TripleNativeModuleTrial){'R539Offline'}elseif($R379NoHurtCamTrial){'R379Offline'}elseif($R307SourceScreenTest){'R307Offline'}elseif($R306PlayerScreenTest){'R306Offline'}elseif($R305SourcePhaseTest){'R305Offline'}elseif($R304EntityRenderTest){'R304Offline'}elseif($R303ChestRenderTest){'R303Offline'}elseif($R302EspWorldTest){'R302Offline'}elseif($R289RosterWorldTest){'R278Offline'}elseif($R224LocalStrafeReadOnlyTest){'R224Offline'}elseif($R217ItemCategoriesTest){'R217Offline'}elseif($R216DisplacementTest){'R216Offline'}elseif($R215VanillaInputTest){'R215Offline'}elseif($R214LocalNoSlowAcceptance){'R214Offline'}elseif($R213LocalActionAcceptance){'R213Offline'}elseif($R209PlayerTickTest){'R209Offline'}elseif($R208LocalWorldTest){'R208Offline'}else{'R207Offline'}
$expectedVanilla='14f0d96d1a56fb4f5c3b2233d00699525893fe5ce3dcf181e7de59120595d298'
$forgeId='1.8.9-forge1.8.9-11.15.1.2318-1.8.9'
$root=(Resolve-Path -LiteralPath $MinecraftRoot).Path
$jdk=(Resolve-Path -LiteralPath $Java8Home).Path
$jar=(Resolve-Path -LiteralPath $ReobfJar).Path
$jni=(Resolve-Path -LiteralPath $NativeJniDir).Path
if ([IO.Path]::GetFullPath($InstanceRoot).TrimEnd('\') -eq $root.TrimEnd('\') -or
    [IO.Path]::GetFullPath($InstanceRoot).StartsWith($root.TrimEnd('\')+'\',
      [StringComparison]::OrdinalIgnoreCase)) {
    throw 'R207 refuses to write to original Minecraft root'
}
if($R539TwoNativeModuleTrial -or $R546TripleNativeModuleTrial) {
  $instance=[IO.Path]::GetFullPath($InstanceRoot).TrimEnd([char[]]'\/')
  $temp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd([char[]]'\/')
  $parent=[IO.Path]::GetDirectoryName($instance)
  $name=[IO.Path]::GetFileName($instance)
  if(-not $parent.Equals($temp,[StringComparison]::OrdinalIgnoreCase) -or
     $name -cnotmatch '^slinkywinky-r539-independent-forge-[A-Za-z0-9_-]{8,80}$') {
    throw 'R541 requires a fresh R539-owned direct TEMP child instance'
  }
}
if($R379NoHurtCamTrial -or $R307SourceScreenTest -or $R306PlayerScreenTest -or $R305SourcePhaseTest -or $R304EntityRenderTest -or $R303ChestRenderTest -or $R302EspWorldTest -or $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or $R216DisplacementTest -or $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest){
  $target=[IO.Path]::GetFullPath($InstanceRoot).Replace('\','/')
  $tmp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).Replace('\','/')
  $prefix=if($R379NoHurtCamTrial){
    '/slinkywinky-r379-independent-forge-[A-Za-z0-9._-]+$'
  }elseif($R307SourceScreenTest){
    '/slinkywinky-r307-independent-forge-[^/]+$'
  }elseif($R306PlayerScreenTest){
    '/slinkywinky-r306-independent-forge-[^/]+$'
  }elseif($R305SourcePhaseTest){
    '/slinkywinky-r305-independent-forge-[^/]+$'
  }elseif($R304EntityRenderTest){
    '/slinkywinky-r304-independent-forge-[^/]+$'
  }elseif($R303ChestRenderTest){
    '/slinkywinky-r303-independent-forge-[^/]+$'
  }elseif($R302EspWorldTest){
    '/slinkywinky-r302-independent-forge-[^/]+$'
  }elseif($R289RosterWorldTest){
    '/slinkywinky-r278-independent-forge-[^/]+$'
  }elseif($R224LocalStrafeReadOnlyTest){
    '/slinkywinky-r224-independent-forge-[^/]+$'
  }elseif($R217ItemCategoriesTest){
    '/slinkywinky-r217-independent-forge-[^/]+$'
  }elseif($R216DisplacementTest){
    '/slinkywinky-r216-independent-forge-[^/]+$'
  }elseif($R215VanillaInputTest){
    '/slinkywinky-r215-independent-forge-[^/]+$'
  }elseif($R214LocalNoSlowAcceptance){
    '/slinkywinky-r214-independent-forge-[^/]+$'
  }elseif($R213LocalActionAcceptance){
    '/slinkywinky-r213-independent-forge-[^/]+$'
  }elseif($R209PlayerTickTest){
    '/slinkywinky-r209-independent-forge-[^/]+$'
  }else{
    '/slinkywinky-r208-independent-forge-[^/]+$'
  }
  if(-not $target.StartsWith($tmp,[StringComparison]::OrdinalIgnoreCase) -or
     $target -notmatch $prefix){
    throw 'R208/R209 local world test requires a fresh named TEMP instance'
  }
}
if (Test-Path -LiteralPath $InstanceRoot) {
    throw 'R207 refuses to overwrite a prior isolated instance'
}
$java=Join-Path $jdk 'bin/java.exe'
if (-not(Test-Path $java) -or -not(Test-Path (Join-Path $jni 'slinkywinky_jni.dll'))) {
    throw 'R207 missing existing JDK8 or first-party JNI DLL'
}
if ((Get-FileHash $jar -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedJar) {
    throw 'R207 reobfuscated preview JAR hash mismatch'
}
$forge=Get-Content -Raw (Join-Path $root "versions/$forgeId/$forgeId.json")|ConvertFrom-Json
$vanilla=Get-Content -Raw (Join-Path $root 'versions/1.8.9/1.8.9.json')|ConvertFrom-Json
if ($forge.inheritsFrom -ne '1.8.9' -or
    $forge.mainClass -ne 'net.minecraft.launchwrapper.Launch' -or
    $forge.id -ne $forgeId) {
    throw 'R207 unsupported installed Forge profile metadata'
}
$mcJar=Join-Path $root 'versions/1.8.9/1.8.9.jar'
if ((Get-FileHash $mcJar -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedVanilla) {
    throw 'R207 vanilla Minecraft 1.8.9 JAR hash mismatch'
}
if (-not(Test-Path (Join-Path $root 'assets/indexes/1.8.json'))) {
    throw 'R207 missing read-only asset index'
}
$libraryPaths=New-Object 'System.Collections.Generic.List[string]'
$nativePaths=New-Object 'System.Collections.Generic.List[string]'
$seen=@{}
foreach($lib in @($forge.libraries)+@($vanilla.libraries)) {
    $parts=$lib.name.Split(':')
    if($parts.Count -ne 3) {throw "R207 unknown Maven coordinate: $($lib.name)"}
    $id=$parts[0]+':'+$parts[1]
    if($seen.ContainsKey($id)){continue}
    $seen[$id]=$true
    $allowed=$true
    if($null -ne $lib.PSObject.Properties['rules'] -and $lib.rules) {
        $allowed=$false
        foreach($rule in $lib.rules) {
            if($null -eq $rule.PSObject.Properties['os'] -or $rule.os.name -eq 'windows') {
                $allowed=$rule.action -eq 'allow'
            }
        }
    }
    if(-not $allowed) {continue}
    $prefix=$parts[0].Replace('.','/')+'/'+$parts[1]+'/'+$parts[2]+'/'+$parts[1]+'-'+$parts[2]
    if($null -ne $lib.PSObject.Properties['natives'] -and $lib.natives) {
        $classifier=[string]$lib.natives.windows
        if(-not $classifier){throw "R207 missing native classifier: $id"}
        # Legacy Mojang metadata uses a Windows architecture placeholder.
        $classifier=$classifier.Replace('arch','64').Replace('$','').Replace('{','').Replace('}','')
        $path=Join-Path $root ('libraries/'+$prefix+'-'+$classifier+'.jar')
        if(-not(Test-Path $path)){throw "R207 native dependency missing: $id/$classifier"}
        $nativePaths.Add($path)
    } else {
        $path=Join-Path $root ('libraries/'+$prefix+'.jar')
        if(-not(Test-Path $path)){throw "R207 library missing: $id"}
        $libraryPaths.Add($path)
    }
}
if($libraryPaths.Count -lt 35 -or $nativePaths.Count -lt 3){
    throw 'R207 incomplete independent profile classpath'
}
$forgeLoader=Join-Path $root "versions/$forgeId/$forgeId.jar"
if(-not(Test-Path $forgeLoader)){throw 'R207 installed Forge loader JAR missing'}
New-Item -ItemType Directory -Path $InstanceRoot|Out-Null
$isolation=(Resolve-Path -LiteralPath $InstanceRoot).Path
$mods=Join-Path $isolation 'mods'
$natives=Join-Path $isolation 'natives'
New-Item -ItemType Directory -Path @($mods,$natives)|Out-Null
$staged=Join-Path $mods 'slinkywinky-preview-r207-reobf.jar'
Copy-Item -LiteralPath $jar -Destination $staged
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$nativeCount=0
foreach($archive in $nativePaths){
    $zip=[IO.Compression.ZipFile]::OpenRead($archive)
    try{
        foreach($entry in $zip.Entries){
            $name=[IO.Path]::GetFileName($entry.FullName)
            if(-not $name.EndsWith('.dll',[StringComparison]::OrdinalIgnoreCase)){continue}
            if($entry.Length -gt 32000000){throw 'R207 oversized native DLL'}
            $target=Join-Path $natives $name
            if(Test-Path $target){throw "R207 colliding DLL: $name"}
            $inputStream=$entry.Open()
            $outputStream=[IO.File]::Create($target)
            try{$inputStream.CopyTo($outputStream)}
            finally{$outputStream.Dispose();$inputStream.Dispose()}
            $nativeCount++
        }
    } finally {$zip.Dispose()}
}
if($nativeCount -lt 3){throw 'R207 required LWJGL/JInput natives not extracted'}
$classpath=(@($libraryPaths.ToArray()) + @($forgeLoader,$mcJar)) -join ';'
$assets=Join-Path $root 'assets'
$javaNatives=$natives+';'+$jni
$argsList=@(
 '-Xms384m','-Xmx2048m',
 "-Djava.library.path=$javaNatives",
 "-Dorg.lwjgl.librarypath=$natives",
 "-Dnet.java.games.input.librarypath=$natives",
 '-Dslinkywinky.renderProbe=true',
 '-Dslinkywinky.startupProbe=true',
 '-Dslinkywinky.sprintObservation=true',
 '-Dslinkywinky.sprint.allowBackwards=true',
 '-cp',$classpath,
 'net.minecraft.launchwrapper.Launch',
 '--username',$offlineUsername,
 '--version',$forgeId,
 '--gameDir',$isolation,
 '--assetsDir',$assets,
 '--assetIndex','1.8',
 '--uuid','00000000000000000000000000000000',
 '--accessToken','0',
 '--userType','legacy',
 '--versionType','Forge',
 '--tweakClass','net.minecraftforge.fml.common.launcher.FMLTweaker',
 '--width','960','--height','540'
)
if($R546TripleNativeModuleTrial){
  # Source-matched R214 pre-consumption Javaagent and three GUI controls.
  $argsList=@(
    "-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r546ThreeNativeModuleTrial=true',
    '-Dslinkywinky.r539UnifiedNativeProfile=true',
    '-Dslinkywinky.r533NaturalJumpTrial=true',
    '-Dslinkywinky.r534NaturalJumpGui=true',
    '-Dslinkywinky.r537NoHitDelayTrial=true',
    '-Dslinkywinky.r538NoHitDelayGui=true')+$argsList
}elseif($R539TwoNativeModuleTrial){
  # Both native owners run ONLY in the exact isolated R539 profile.
  # The only action targets are the existing jumpTicks and
  # leftClickCounter fields, and both modules start OFF.
  $argsList=@(
    '-Dslinkywinky.r539UnifiedNativeProfile=true',
    '-Dslinkywinky.r533NaturalJumpTrial=true',
    '-Dslinkywinky.r534NaturalJumpGui=true',
    '-Dslinkywinky.r537NoHitDelayTrial=true',
    '-Dslinkywinky.r538NoHitDelayGui=true')+$argsList
}elseif($R379NoHurtCamTrial){
  # Only the local Forge field trial can write, for six render frames.
  $argsList=@('-Dslinkywinky.r379NoHurtCamForgeTrial=true')+$argsList
}elseif($R307SourceScreenTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true',
    '-Dslinkywinky.r306PlayerScreenRenderProbe=true',
    '-Dslinkywinky.r306PlayerScreenLocalWorldTest=true',
    '-Dslinkywinky.r307SourceScreenGeometryTest=true',
    '-Dslinkywinky.r307SourceScreenLocalWorldTest=true')+$argsList
}elseif($R306PlayerScreenTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true',
    '-Dslinkywinky.r306PlayerScreenRenderProbe=true',
    '-Dslinkywinky.r306PlayerScreenLocalWorldTest=true')+$argsList
}elseif($R305SourcePhaseTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true')+$argsList
}elseif($R304EntityRenderTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r304EntityLocalWorldTest=true')+$argsList
}elseif($R303ChestRenderTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r303ChestLocalWorldTest=true')+$argsList
}elseif($R302EspWorldTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r302EspLocalWorldTest=true')+$argsList
}elseif($R289RosterWorldTest){
  $argsList=@(
    '-Dslinkywinky.r289RosterLocalWorldTest=true',
    '-Dslinkywinky.r278RosterReadOnlyProbe=true',
    '-Dslinkywinky.r283NativeRosterReadOnlyProbe=true',
    '-Dslinkywinky.r283AntiBotUuidMode=0')+$argsList
}elseif($R224LocalStrafeReadOnlyTest){
  # Opt-in real in-world *read-only* JNI Strafe proposal: no Javaagent,
  # gameplay motion write, packet modification, or original input hooks.
  $argsList=@('-Dslinkywinky.r224LocalStrafeReadOnlyTest=true')+$argsList
}elseif($R217ItemCategoriesTest){
  # Separate sword and consumable native No Slow test; exact hash pin,
  # dummy profile and TEMP-only world. R216 remains reproducible.
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r217ItemCategoriesTest=true')+$argsList
}elseif($R216DisplacementTest){
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r216DisplacementTest=true')+$argsList
}elseif($R215VanillaInputTest){
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r215VanillaInputTest=true')+$argsList
}elseif($R214LocalNoSlowAcceptance){
  # Earlier R214 test remains unchanged and hash pinned.
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r214LocalNoSlowAcceptance=true')+$argsList
}elseif($R213LocalActionAcceptance){
  $argsList=@('-Dslinkywinky.r213LocalActionAcceptance=true')+$argsList
}elseif($R209PlayerTickTest){
  $argsList=@('-Dslinkywinky.r209PlayerTickTest=true')+$argsList
}elseif($R208LocalWorldTest){
  $argsList=@('-Dslinkywinky.r208LocalWorldTest=true')+$argsList
}
$evidence=Join-Path $isolation 'R207_INDEPENDENT_FORGE_PREFLIGHT.txt'
@(
 'R207_INDEPENDENT_FORGE_PREFLIGHT_PASS'
 "REOBF_SHA256=$expectedJar"
 "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE=$([bool]$R539TwoNativeModuleTrial)"
 "R546_THREE_NATIVE_MODULE_LOCAL_PROFILE=$([bool]$R546TripleNativeModuleTrial)"
 "R546_EXPECTED_SOURCE_JAR_SHA256=$([string]$R546ExpectedJarSha256)"
 "R546_EXPLICIT_POST_SLOW_AGENT=$([bool]$R546TripleNativeModuleTrial)"
 "R539_EXPECTED_SOURCE_JAR_SHA256=$([string]$R539ExpectedJarSha256)"
 "ISOLATED_WORLD_TEST=$([bool]($R305SourcePhaseTest -or $R304EntityRenderTest -or $R303ChestRenderTest -or $R302EspWorldTest -or $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or $R224LocalStrafeReadOnlyTest))"
 "R379_NO_HURT_CAM_RENDER_TRIAL=$([bool]$R379NoHurtCamTrial)"
 "R307_SOURCE_SCREEN_TEST=$([bool]$R307SourceScreenTest)"
 "R307_ORIGINAL_GEOMETRY_AND_HEALTH_TEST=$([bool]$R307SourceScreenTest)"
 "R306_PLAYER_SCREEN_TEST=$([bool]$R306PlayerScreenTest)"
 "R306_NATIVE_EVENT7_SCREEN=$([bool]$R306PlayerScreenTest)"
 "R305_NATIVE_SOURCE_PHASE_TEST=$([bool]$R305SourcePhaseTest)"
 "R305_NATIVE_SOURCE_PHASES_R0_R18_R6_R7_R26=$([bool]$R305SourcePhaseTest)"
 "R304_ENTITY_RENDER_TEST=$([bool]$R304EntityRenderTest)"
 "R304_ENTITY_NATIVE_READONLY=$([bool]$R304EntityRenderTest)"
 "R303_CHEST_RENDER_TEST=$([bool]$R303ChestRenderTest)"
 "R303_CHEST_NATIVE_READONLY=$([bool]$R303ChestRenderTest)"
 "R302_ESP_WORLD_TEST=$([bool]$R302EspWorldTest)"
 "R302_ESP_NATIVE_READONLY=$([bool]$R302EspWorldTest)"
 "R289_ROSTER_WORLD_TEST=$([bool]$R289RosterWorldTest)"
 "R289_ROSTER_NATIVE_READONLY=$([bool]$R289RosterWorldTest)"
 "NATIVE_JNI_SHA256=$((Get-FileHash (Join-Path $jni 'slinkywinky_jni.dll') -Algorithm SHA256).Hash.ToLowerInvariant())"
 "R224_LOCAL_STRAFE_READONLY=$([bool]$R224LocalStrafeReadOnlyTest)"
 "PLAYER_TICK_TEST=$([bool]$R209PlayerTickTest)"
 "R213_LOCAL_ACTION_ACCEPTANCE=$([bool]$R213LocalActionAcceptance)"
 "R214_EXPLICIT_POST_SLOW_AGENT=$([bool]$R214LocalNoSlowAcceptance)"
 "R215_VANILLA_INPUT_TEST=$([bool]$R215VanillaInputTest)"
 "R216_DISPLACEMENT_TEST=$([bool]$R216DisplacementTest)"
 "R217_ITEM_CATEGORIES_TEST=$([bool]$R217ItemCategoriesTest)"
 "MC_SHA256=$expectedVanilla"
 "LIBRARY_COUNT=$($libraryPaths.Count)"
 "NATIVE_ARCHIVES=$($nativePaths.Count)"
 "DLL_COUNT=$nativeCount"
 "STAGED_MOD=$staged"
 'PROFILE=ISOLATED_TEMPORARY'
 'LOGIN=OFFLINE_DUMMY'
 'ORIGINAL_MINECRAFT_LIBRARIES_AND_ASSETS=READ_ONLY'
) | Set-Content -LiteralPath $evidence -Encoding ASCII
Write-Output "R207_INDEPENDENT_FORGE_PREFLIGHT_PASS libraries=$($libraryPaths.Count) natives=$nativeCount"
Write-Output "R207_STAGED_MOD=$staged"
if($R546TripleNativeModuleTrial) {
  Write-Output "R550_THREE_NATIVE_MODULE_PREFLIGHT_PASS username=$offlineUsername profile=$isolation"
  Write-Output 'R550_NATIVE_CONTROLS=F8_NoSlow,F9_NoHitDelay,F10_NoJumpDelay'
  Write-Output 'R550_INPUT_PROVENANCE=local_inworld_acceptance_required'
}elseif($R539TwoNativeModuleTrial) {
  Write-Output "R541_TWO_NATIVE_MODULE_PREFLIGHT_PASS username=$offlineUsername profile=$isolation"
  Write-Output 'R541_NATIVE_CONTROLS=F10_NoJumpDelay,F9_NoHitDelay'
  Write-Output 'R541_INPUT_PROVENANCE=local_inworld_acceptance_required'
}
if(-not $Launch){exit 0}
$quoted=($argsList|ForEach-Object{'"'+[string]$_+'" '}) -join ''
$log=Join-Path $isolation 'r207-forge-stdout.log'
$err=Join-Path $isolation 'r207-forge-stderr.log'
$p=Start-Process -FilePath $java -ArgumentList $quoted -PassThru -RedirectStandardOutput $log -RedirectStandardError $err -WorkingDirectory $isolation
Write-Output "R207_INDEPENDENT_FORGE_STARTED_PID=$($p.Id)"
Write-Output "R207_LOG=$log"
 -or
     $R539TwoNativeModuleTrial -or $R539ExpectedJarSha256) {
    throw 'R550 requires independently reviewed three-module JAR digest'
  }
  if($env:SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS -ne '1' -or
     $env:SLINKYWINKY_R546_THREE_NATIVE_ACTIONS -ne '1') {
    throw 'R550 both independent local-action consents are required'
  }
  if($R379NoHurtCamTrial -or $R307SourceScreenTest -or
     $R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R224LocalStrafeReadOnlyTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R379ExpectedJarSha256 -or $R307ExpectedJarSha256 -or
     $R306ExpectedJarSha256 -or $R305ExpectedJarSha256 -or
     $R304ExpectedJarSha256 -or $R303ExpectedJarSha256 -or
     $R302ExpectedJarSha256) {
    throw 'R550 three native module trial must be the ONLY acceptance mode'
  }
}elseif($R546ExpectedJarSha256) {
  throw 'R550 triple digest cannot override unrelated test mode'
}
# R541: R539 is a NEW isolated dual-module profile, not a bypass for
# older pinned single-feature modes. Source JAR SHA is supplied
# explicitly and verified against the actual staged artifact.
if($R539TwoNativeModuleTrial) {
  if($R539ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$') {
    throw 'R541 requires exact reviewed R539 reobfuscated Forge JAR SHA256'
  }
  if($env:SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS -ne '1') {
    throw 'R541 independent two-module local-action consent missing'
  }
  if($R379NoHurtCamTrial -or $R307SourceScreenTest -or
     $R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R224LocalStrafeReadOnlyTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R379ExpectedJarSha256 -or $R307ExpectedJarSha256 -or
     $R306ExpectedJarSha256 -or $R305ExpectedJarSha256 -or
     $R304ExpectedJarSha256 -or $R303ExpectedJarSha256 -or
     $R302ExpectedJarSha256) {
    throw 'R541 dual native module trial must be the ONLY acceptance mode'
  }
}elseif($R539ExpectedJarSha256) {
  throw 'R541 expected JAR SHA cannot override an unrelated mode'
}
# R379 is a separate SHA-pinned, source-authenticated local-world mode.
if($R379NoHurtCamTrial) {
  if($R379ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$') {
    throw 'R379 requires exact 64-character artifact SHA256'
  }
  if($R307SourceScreenTest -or $R306PlayerScreenTest -or
     $R305SourcePhaseTest -or $R304EntityRenderTest -or
     $R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R224LocalStrafeReadOnlyTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R302ExpectedJarSha256 -or
     $R303ExpectedJarSha256 -or $R304ExpectedJarSha256 -or
     $R305ExpectedJarSha256 -or $R306ExpectedJarSha256 -or
     $R307ExpectedJarSha256) {
    throw 'R379 must be the only source-recovery acceptance mode'
  }
} elseif($R379ExpectedJarSha256) {
  throw 'R379 JAR SHA256 may only be supplied with its test switch'
}
if($R307SourceScreenTest){
  if($R307ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R307ExpectedJarSha256.ToLowerInvariant() -ne 'f9a2e95fe689b2f59bd964935abaf1275cf1258773e16cd2cb472aa8625bf0c7')
    {throw 'R307 requires the exact reviewed Forge JAR SHA256'}
  if($R306PlayerScreenTest -or $R305SourcePhaseTest -or
     $R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R307 must be the only selected isolated test mode'}
}elseif($R307ExpectedJarSha256)
  {throw 'R307 SHA256 cannot override other test modes'}
if($R306PlayerScreenTest){
  if($R306ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R306ExpectedJarSha256.ToLowerInvariant() -ne '0e61015ff788f21280d87213b6cf743489de2f4b9ee35f422922c1913b676c34')
    {throw 'R306 requires the exact independently verified Forge JAR SHA256'}
  if($R305SourcePhaseTest -or $R304EntityRenderTest -or
     $R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R208LocalWorldTest -or
     $R209PlayerTickTest -or $R213LocalActionAcceptance -or
     $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or
     $R216DisplacementTest -or $R217ItemCategoriesTest -or
     $R224LocalStrafeReadOnlyTest)
    {throw 'R306 must be the only selected TEMP acceptance mode'}
}elseif($R306ExpectedJarSha256)
  {throw 'R306 digest cannot override another mode'}
if($R305SourcePhaseTest){
  if($R305ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R305ExpectedJarSha256.ToLowerInvariant() -ne '05e6f837f7ba2c953f1e2974bca364f63348e1bd32b8b084cb1c1664ac60aa0b')
    {throw 'R305 requires exact reviewed Forge preview JAR SHA256'}
  if($R304EntityRenderTest -or $R303ChestRenderTest -or
     $R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R305 source-phase acceptance must be isolated'}
}elseif($R305ExpectedJarSha256)
  {throw 'R305 digest cannot override earlier test modes'}
if($R304EntityRenderTest){
  if($R304ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R304ExpectedJarSha256.ToLowerInvariant() -ne '03cd60d6afaf031c7b7a83d81bac0b820b95b37eb2f32861460696a700f5ae38')
    {throw 'R304 requires the exact SHA-pinned Forge preview JAR'}
  if($R303ChestRenderTest -or $R302EspWorldTest -or
     $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R304 must be the only isolated test mode'}
}elseif($R304ExpectedJarSha256)
  {throw 'R304 SHA256 cannot override earlier test modes'}
if($R303ChestRenderTest){
  if($R303ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R303ExpectedJarSha256.ToLowerInvariant() -ne 'b289870834ec50fc290955427304d4aea6114b925949da6a9e0670d97ec9ff48')
    {throw 'R303 requires the exact reviewed GitHub Forge preview SHA256'}
  if($R302EspWorldTest -or $R289RosterWorldTest -or
     $R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)
    {throw 'R303 must be the only selected isolated test'}
}elseif($R303ExpectedJarSha256)
  {throw 'R303 expected digest may not override another test'}
if($R302EspWorldTest){
  if($R302ExpectedJarSha256 -notmatch '^[0-9a-fA-F]{64}$' -or
     $R302ExpectedJarSha256.ToLowerInvariant() -ne 'b4967fb970e2f369179b8268add1be5a80a8fcd7bba79d69659597213355ebe5')
    {throw 'R302 requires the exact SHA-pinned GitHub Forge artifact'}
  if($R208LocalWorldTest -or $R209PlayerTickTest -or
     $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
     $R215VanillaInputTest -or $R216DisplacementTest -or
     $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest -or
     $R289RosterWorldTest)
    {throw 'R302 must be the only selected test mode'}
}elseif($R302ExpectedJarSha256)
  {throw 'R302 JAR SHA cannot override older SHA-pinned test modes'}
if($R224LocalStrafeReadOnlyTest -and
   ($R208LocalWorldTest -or $R209PlayerTickTest -or
    $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
    $R215VanillaInputTest -or $R216DisplacementTest -or
    $R217ItemCategoriesTest -or $R289RosterWorldTest)){
  throw 'R224 read-only native Strafe must be the ONLY selected test mode'
}
if($R289RosterWorldTest -and
   ($R208LocalWorldTest -or $R209PlayerTickTest -or
    $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or
    $R215VanillaInputTest -or $R216DisplacementTest -or
    $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest)) {
  throw 'R289 real roster test must be the ONLY selected mode'
}
$expectedJar=if($R539TwoNativeModuleTrial){
  $R539ExpectedJarSha256.ToLowerInvariant()
}elseif($R379NoHurtCamTrial){
  $R379ExpectedJarSha256.ToLowerInvariant()
}elseif($R307SourceScreenTest){
  'f9a2e95fe689b2f59bd964935abaf1275cf1258773e16cd2cb472aa8625bf0c7'
}elseif($R306PlayerScreenTest){
  '0e61015ff788f21280d87213b6cf743489de2f4b9ee35f422922c1913b676c34'
}elseif($R305SourcePhaseTest){
  '05e6f837f7ba2c953f1e2974bca364f63348e1bd32b8b084cb1c1664ac60aa0b'
}elseif($R304EntityRenderTest){
  '03cd60d6afaf031c7b7a83d81bac0b820b95b37eb2f32861460696a700f5ae38'
}elseif($R303ChestRenderTest){
  'b289870834ec50fc290955427304d4aea6114b925949da6a9e0670d97ec9ff48'
}elseif($R302EspWorldTest){
  'b4967fb970e2f369179b8268add1be5a80a8fcd7bba79d69659597213355ebe5'
}elseif($R289RosterWorldTest){
  '37ed0d9ec4319ae7ffeefce19787394d6de1d75214c27f063b85c461ea62a807'
}elseif($R224LocalStrafeReadOnlyTest){
  'ba8759cec99148cf14b31ad4e4b2c7ec06abe387a9730e3a0bb8586d60b2d345'
}elseif($R217ItemCategoriesTest){
  '8f03d30da031aeb21d72eb0dbc5cd337b09aadfdc673988101bb64a28b29bcff'
}elseif($R216DisplacementTest){
  'a4ef40b697019fdc209e31ee7b6e6453eb6326e952add4533033d05ad70ae08d'
}elseif($R215VanillaInputTest){
  '6620805e5f26438560e72a2f96280ca95f3d351323edde385ede37ed9b5e3915'
}elseif($R214LocalNoSlowAcceptance){
  'aa7bb470c3c5996ed08fa16d8962abe4aed0e8ae3ca07c5909351904452d78d8'
}elseif($R213LocalActionAcceptance){
  '45cfc71bd182c05393f79b718e5a7c330cf23ad2bdb137df69586c9921774bd2'
}elseif($R209PlayerTickTest){
  '27b7f8e707f90b3e4a5f5d56a7d7aa1e02aab55829c46fad494eb8b3771f8de2'
}elseif($R208LocalWorldTest){
  '5084bfce416abc8527f7e0e61f104378e104496e0eee40d6828a2b37970a5c0f'
}else{
  'f331bb3367236b15846288b3afb3c4d054d0e1b5bab941290e78dff121769e87'
}
$offlineUsername=if($R539TwoNativeModuleTrial){'R539Offline'}elseif($R379NoHurtCamTrial){'R379Offline'}elseif($R307SourceScreenTest){'R307Offline'}elseif($R306PlayerScreenTest){'R306Offline'}elseif($R305SourcePhaseTest){'R305Offline'}elseif($R304EntityRenderTest){'R304Offline'}elseif($R303ChestRenderTest){'R303Offline'}elseif($R302EspWorldTest){'R302Offline'}elseif($R289RosterWorldTest){'R278Offline'}elseif($R224LocalStrafeReadOnlyTest){'R224Offline'}elseif($R217ItemCategoriesTest){'R217Offline'}elseif($R216DisplacementTest){'R216Offline'}elseif($R215VanillaInputTest){'R215Offline'}elseif($R214LocalNoSlowAcceptance){'R214Offline'}elseif($R213LocalActionAcceptance){'R213Offline'}elseif($R209PlayerTickTest){'R209Offline'}elseif($R208LocalWorldTest){'R208Offline'}else{'R207Offline'}
$expectedVanilla='14f0d96d1a56fb4f5c3b2233d00699525893fe5ce3dcf181e7de59120595d298'
$forgeId='1.8.9-forge1.8.9-11.15.1.2318-1.8.9'
$root=(Resolve-Path -LiteralPath $MinecraftRoot).Path
$jdk=(Resolve-Path -LiteralPath $Java8Home).Path
$jar=(Resolve-Path -LiteralPath $ReobfJar).Path
$jni=(Resolve-Path -LiteralPath $NativeJniDir).Path
if ([IO.Path]::GetFullPath($InstanceRoot).TrimEnd('\') -eq $root.TrimEnd('\') -or
    [IO.Path]::GetFullPath($InstanceRoot).StartsWith($root.TrimEnd('\')+'\',
      [StringComparison]::OrdinalIgnoreCase)) {
    throw 'R207 refuses to write to original Minecraft root'
}
if($R539TwoNativeModuleTrial) {
  $instance=[IO.Path]::GetFullPath($InstanceRoot).TrimEnd([char[]]'\/')
  $temp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).TrimEnd([char[]]'\/')
  $parent=[IO.Path]::GetDirectoryName($instance)
  $name=[IO.Path]::GetFileName($instance)
  if(-not $parent.Equals($temp,[StringComparison]::OrdinalIgnoreCase) -or
     $name -cnotmatch '^slinkywinky-r539-independent-forge-[A-Za-z0-9_-]{8,80}$') {
    throw 'R541 requires a fresh R539-owned direct TEMP child instance'
  }
}
if($R379NoHurtCamTrial -or $R307SourceScreenTest -or $R306PlayerScreenTest -or $R305SourcePhaseTest -or $R304EntityRenderTest -or $R303ChestRenderTest -or $R302EspWorldTest -or $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or $R213LocalActionAcceptance -or $R214LocalNoSlowAcceptance -or $R215VanillaInputTest -or $R216DisplacementTest -or $R217ItemCategoriesTest -or $R224LocalStrafeReadOnlyTest){
  $target=[IO.Path]::GetFullPath($InstanceRoot).Replace('\','/')
  $tmp=[IO.Path]::GetFullPath([IO.Path]::GetTempPath()).Replace('\','/')
  $prefix=if($R379NoHurtCamTrial){
    '/slinkywinky-r379-independent-forge-[A-Za-z0-9._-]+$'
  }elseif($R307SourceScreenTest){
    '/slinkywinky-r307-independent-forge-[^/]+$'
  }elseif($R306PlayerScreenTest){
    '/slinkywinky-r306-independent-forge-[^/]+$'
  }elseif($R305SourcePhaseTest){
    '/slinkywinky-r305-independent-forge-[^/]+$'
  }elseif($R304EntityRenderTest){
    '/slinkywinky-r304-independent-forge-[^/]+$'
  }elseif($R303ChestRenderTest){
    '/slinkywinky-r303-independent-forge-[^/]+$'
  }elseif($R302EspWorldTest){
    '/slinkywinky-r302-independent-forge-[^/]+$'
  }elseif($R289RosterWorldTest){
    '/slinkywinky-r278-independent-forge-[^/]+$'
  }elseif($R224LocalStrafeReadOnlyTest){
    '/slinkywinky-r224-independent-forge-[^/]+$'
  }elseif($R217ItemCategoriesTest){
    '/slinkywinky-r217-independent-forge-[^/]+$'
  }elseif($R216DisplacementTest){
    '/slinkywinky-r216-independent-forge-[^/]+$'
  }elseif($R215VanillaInputTest){
    '/slinkywinky-r215-independent-forge-[^/]+$'
  }elseif($R214LocalNoSlowAcceptance){
    '/slinkywinky-r214-independent-forge-[^/]+$'
  }elseif($R213LocalActionAcceptance){
    '/slinkywinky-r213-independent-forge-[^/]+$'
  }elseif($R209PlayerTickTest){
    '/slinkywinky-r209-independent-forge-[^/]+$'
  }else{
    '/slinkywinky-r208-independent-forge-[^/]+$'
  }
  if(-not $target.StartsWith($tmp,[StringComparison]::OrdinalIgnoreCase) -or
     $target -notmatch $prefix){
    throw 'R208/R209 local world test requires a fresh named TEMP instance'
  }
}
if (Test-Path -LiteralPath $InstanceRoot) {
    throw 'R207 refuses to overwrite a prior isolated instance'
}
$java=Join-Path $jdk 'bin/java.exe'
if (-not(Test-Path $java) -or -not(Test-Path (Join-Path $jni 'slinkywinky_jni.dll'))) {
    throw 'R207 missing existing JDK8 or first-party JNI DLL'
}
if ((Get-FileHash $jar -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedJar) {
    throw 'R207 reobfuscated preview JAR hash mismatch'
}
$forge=Get-Content -Raw (Join-Path $root "versions/$forgeId/$forgeId.json")|ConvertFrom-Json
$vanilla=Get-Content -Raw (Join-Path $root 'versions/1.8.9/1.8.9.json')|ConvertFrom-Json
if ($forge.inheritsFrom -ne '1.8.9' -or
    $forge.mainClass -ne 'net.minecraft.launchwrapper.Launch' -or
    $forge.id -ne $forgeId) {
    throw 'R207 unsupported installed Forge profile metadata'
}
$mcJar=Join-Path $root 'versions/1.8.9/1.8.9.jar'
if ((Get-FileHash $mcJar -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expectedVanilla) {
    throw 'R207 vanilla Minecraft 1.8.9 JAR hash mismatch'
}
if (-not(Test-Path (Join-Path $root 'assets/indexes/1.8.json'))) {
    throw 'R207 missing read-only asset index'
}
$libraryPaths=New-Object 'System.Collections.Generic.List[string]'
$nativePaths=New-Object 'System.Collections.Generic.List[string]'
$seen=@{}
foreach($lib in @($forge.libraries)+@($vanilla.libraries)) {
    $parts=$lib.name.Split(':')
    if($parts.Count -ne 3) {throw "R207 unknown Maven coordinate: $($lib.name)"}
    $id=$parts[0]+':'+$parts[1]
    if($seen.ContainsKey($id)){continue}
    $seen[$id]=$true
    $allowed=$true
    if($null -ne $lib.PSObject.Properties['rules'] -and $lib.rules) {
        $allowed=$false
        foreach($rule in $lib.rules) {
            if($null -eq $rule.PSObject.Properties['os'] -or $rule.os.name -eq 'windows') {
                $allowed=$rule.action -eq 'allow'
            }
        }
    }
    if(-not $allowed) {continue}
    $prefix=$parts[0].Replace('.','/')+'/'+$parts[1]+'/'+$parts[2]+'/'+$parts[1]+'-'+$parts[2]
    if($null -ne $lib.PSObject.Properties['natives'] -and $lib.natives) {
        $classifier=[string]$lib.natives.windows
        if(-not $classifier){throw "R207 missing native classifier: $id"}
        # Legacy Mojang metadata uses a Windows architecture placeholder.
        $classifier=$classifier.Replace('arch','64').Replace('$','').Replace('{','').Replace('}','')
        $path=Join-Path $root ('libraries/'+$prefix+'-'+$classifier+'.jar')
        if(-not(Test-Path $path)){throw "R207 native dependency missing: $id/$classifier"}
        $nativePaths.Add($path)
    } else {
        $path=Join-Path $root ('libraries/'+$prefix+'.jar')
        if(-not(Test-Path $path)){throw "R207 library missing: $id"}
        $libraryPaths.Add($path)
    }
}
if($libraryPaths.Count -lt 35 -or $nativePaths.Count -lt 3){
    throw 'R207 incomplete independent profile classpath'
}
$forgeLoader=Join-Path $root "versions/$forgeId/$forgeId.jar"
if(-not(Test-Path $forgeLoader)){throw 'R207 installed Forge loader JAR missing'}
New-Item -ItemType Directory -Path $InstanceRoot|Out-Null
$isolation=(Resolve-Path -LiteralPath $InstanceRoot).Path
$mods=Join-Path $isolation 'mods'
$natives=Join-Path $isolation 'natives'
New-Item -ItemType Directory -Path @($mods,$natives)|Out-Null
$staged=Join-Path $mods 'slinkywinky-preview-r207-reobf.jar'
Copy-Item -LiteralPath $jar -Destination $staged
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$nativeCount=0
foreach($archive in $nativePaths){
    $zip=[IO.Compression.ZipFile]::OpenRead($archive)
    try{
        foreach($entry in $zip.Entries){
            $name=[IO.Path]::GetFileName($entry.FullName)
            if(-not $name.EndsWith('.dll',[StringComparison]::OrdinalIgnoreCase)){continue}
            if($entry.Length -gt 32000000){throw 'R207 oversized native DLL'}
            $target=Join-Path $natives $name
            if(Test-Path $target){throw "R207 colliding DLL: $name"}
            $inputStream=$entry.Open()
            $outputStream=[IO.File]::Create($target)
            try{$inputStream.CopyTo($outputStream)}
            finally{$outputStream.Dispose();$inputStream.Dispose()}
            $nativeCount++
        }
    } finally {$zip.Dispose()}
}
if($nativeCount -lt 3){throw 'R207 required LWJGL/JInput natives not extracted'}
$classpath=(@($libraryPaths.ToArray()) + @($forgeLoader,$mcJar)) -join ';'
$assets=Join-Path $root 'assets'
$javaNatives=$natives+';'+$jni
$argsList=@(
 '-Xms384m','-Xmx2048m',
 "-Djava.library.path=$javaNatives",
 "-Dorg.lwjgl.librarypath=$natives",
 "-Dnet.java.games.input.librarypath=$natives",
 '-Dslinkywinky.renderProbe=true',
 '-Dslinkywinky.startupProbe=true',
 '-Dslinkywinky.sprintObservation=true',
 '-Dslinkywinky.sprint.allowBackwards=true',
 '-cp',$classpath,
 'net.minecraft.launchwrapper.Launch',
 '--username',$offlineUsername,
 '--version',$forgeId,
 '--gameDir',$isolation,
 '--assetsDir',$assets,
 '--assetIndex','1.8',
 '--uuid','00000000000000000000000000000000',
 '--accessToken','0',
 '--userType','legacy',
 '--versionType','Forge',
 '--tweakClass','net.minecraftforge.fml.common.launcher.FMLTweaker',
 '--width','960','--height','540'
)
if($R539TwoNativeModuleTrial){
  # Both native owners run ONLY in the exact isolated R539 profile.
  # The only action targets are the existing jumpTicks and
  # leftClickCounter fields, and both modules start OFF.
  $argsList=@(
    '-Dslinkywinky.r539UnifiedNativeProfile=true',
    '-Dslinkywinky.r533NaturalJumpTrial=true',
    '-Dslinkywinky.r534NaturalJumpGui=true',
    '-Dslinkywinky.r537NoHitDelayTrial=true',
    '-Dslinkywinky.r538NoHitDelayGui=true')+$argsList
}elseif($R379NoHurtCamTrial){
  # Only the local Forge field trial can write, for six render frames.
  $argsList=@('-Dslinkywinky.r379NoHurtCamForgeTrial=true')+$argsList
}elseif($R307SourceScreenTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true',
    '-Dslinkywinky.r306PlayerScreenRenderProbe=true',
    '-Dslinkywinky.r306PlayerScreenLocalWorldTest=true',
    '-Dslinkywinky.r307SourceScreenGeometryTest=true',
    '-Dslinkywinky.r307SourceScreenLocalWorldTest=true')+$argsList
}elseif($R306PlayerScreenTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true',
    '-Dslinkywinky.r306PlayerScreenRenderProbe=true',
    '-Dslinkywinky.r306PlayerScreenLocalWorldTest=true')+$argsList
}elseif($R305SourcePhaseTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r305SourcePhaseTest=true',
    '-Dslinkywinky.r305SourcePhaseLocalWorldTest=true')+$argsList
}elseif($R304EntityRenderTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r304EntityRenderProbe=true',
    '-Dslinkywinky.r304EntityLocalWorldTest=true')+$argsList
}elseif($R303ChestRenderTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r303ChestRenderProbe=true',
    '-Dslinkywinky.r303ChestLocalWorldTest=true')+$argsList
}elseif($R302EspWorldTest){
  $argsList=@(
    '-Dslinkywinky.r300EspReadOnlyProbe=true',
    '-Dslinkywinky.r301NativeEspReadOnlyProbe=true',
    '-Dslinkywinky.r302EspLocalWorldTest=true')+$argsList
}elseif($R289RosterWorldTest){
  $argsList=@(
    '-Dslinkywinky.r289RosterLocalWorldTest=true',
    '-Dslinkywinky.r278RosterReadOnlyProbe=true',
    '-Dslinkywinky.r283NativeRosterReadOnlyProbe=true',
    '-Dslinkywinky.r283AntiBotUuidMode=0')+$argsList
}elseif($R224LocalStrafeReadOnlyTest){
  # Opt-in real in-world *read-only* JNI Strafe proposal: no Javaagent,
  # gameplay motion write, packet modification, or original input hooks.
  $argsList=@('-Dslinkywinky.r224LocalStrafeReadOnlyTest=true')+$argsList
}elseif($R217ItemCategoriesTest){
  # Separate sword and consumable native No Slow test; exact hash pin,
  # dummy profile and TEMP-only world. R216 remains reproducible.
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r217ItemCategoriesTest=true')+$argsList
}elseif($R216DisplacementTest){
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r216DisplacementTest=true')+$argsList
}elseif($R215VanillaInputTest){
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r215VanillaInputTest=true')+$argsList
}elseif($R214LocalNoSlowAcceptance){
  # Earlier R214 test remains unchanged and hash pinned.
  $argsList=@("-javaagent:$staged",
    '-Dslinkywinky.r214NoSlowAgent=true',
    '-Dslinkywinky.r214LocalNoSlowAcceptance=true')+$argsList
}elseif($R213LocalActionAcceptance){
  $argsList=@('-Dslinkywinky.r213LocalActionAcceptance=true')+$argsList
}elseif($R209PlayerTickTest){
  $argsList=@('-Dslinkywinky.r209PlayerTickTest=true')+$argsList
}elseif($R208LocalWorldTest){
  $argsList=@('-Dslinkywinky.r208LocalWorldTest=true')+$argsList
}
$evidence=Join-Path $isolation 'R207_INDEPENDENT_FORGE_PREFLIGHT.txt'
@(
 'R207_INDEPENDENT_FORGE_PREFLIGHT_PASS'
 "REOBF_SHA256=$expectedJar"
 "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE=$([bool]$R539TwoNativeModuleTrial)"
 "R539_EXPECTED_SOURCE_JAR_SHA256=$([string]$R539ExpectedJarSha256)"
 "ISOLATED_WORLD_TEST=$([bool]($R305SourcePhaseTest -or $R304EntityRenderTest -or $R303ChestRenderTest -or $R302EspWorldTest -or $R289RosterWorldTest -or $R208LocalWorldTest -or $R209PlayerTickTest -or $R224LocalStrafeReadOnlyTest))"
 "R379_NO_HURT_CAM_RENDER_TRIAL=$([bool]$R379NoHurtCamTrial)"
 "R307_SOURCE_SCREEN_TEST=$([bool]$R307SourceScreenTest)"
 "R307_ORIGINAL_GEOMETRY_AND_HEALTH_TEST=$([bool]$R307SourceScreenTest)"
 "R306_PLAYER_SCREEN_TEST=$([bool]$R306PlayerScreenTest)"
 "R306_NATIVE_EVENT7_SCREEN=$([bool]$R306PlayerScreenTest)"
 "R305_NATIVE_SOURCE_PHASE_TEST=$([bool]$R305SourcePhaseTest)"
 "R305_NATIVE_SOURCE_PHASES_R0_R18_R6_R7_R26=$([bool]$R305SourcePhaseTest)"
 "R304_ENTITY_RENDER_TEST=$([bool]$R304EntityRenderTest)"
 "R304_ENTITY_NATIVE_READONLY=$([bool]$R304EntityRenderTest)"
 "R303_CHEST_RENDER_TEST=$([bool]$R303ChestRenderTest)"
 "R303_CHEST_NATIVE_READONLY=$([bool]$R303ChestRenderTest)"
 "R302_ESP_WORLD_TEST=$([bool]$R302EspWorldTest)"
 "R302_ESP_NATIVE_READONLY=$([bool]$R302EspWorldTest)"
 "R289_ROSTER_WORLD_TEST=$([bool]$R289RosterWorldTest)"
 "R289_ROSTER_NATIVE_READONLY=$([bool]$R289RosterWorldTest)"
 "NATIVE_JNI_SHA256=$((Get-FileHash (Join-Path $jni 'slinkywinky_jni.dll') -Algorithm SHA256).Hash.ToLowerInvariant())"
 "R224_LOCAL_STRAFE_READONLY=$([bool]$R224LocalStrafeReadOnlyTest)"
 "PLAYER_TICK_TEST=$([bool]$R209PlayerTickTest)"
 "R213_LOCAL_ACTION_ACCEPTANCE=$([bool]$R213LocalActionAcceptance)"
 "R214_EXPLICIT_POST_SLOW_AGENT=$([bool]$R214LocalNoSlowAcceptance)"
 "R215_VANILLA_INPUT_TEST=$([bool]$R215VanillaInputTest)"
 "R216_DISPLACEMENT_TEST=$([bool]$R216DisplacementTest)"
 "R217_ITEM_CATEGORIES_TEST=$([bool]$R217ItemCategoriesTest)"
 "MC_SHA256=$expectedVanilla"
 "LIBRARY_COUNT=$($libraryPaths.Count)"
 "NATIVE_ARCHIVES=$($nativePaths.Count)"
 "DLL_COUNT=$nativeCount"
 "STAGED_MOD=$staged"
 'PROFILE=ISOLATED_TEMPORARY'
 'LOGIN=OFFLINE_DUMMY'
 'ORIGINAL_MINECRAFT_LIBRARIES_AND_ASSETS=READ_ONLY'
) | Set-Content -LiteralPath $evidence -Encoding ASCII
Write-Output "R207_INDEPENDENT_FORGE_PREFLIGHT_PASS libraries=$($libraryPaths.Count) natives=$nativeCount"
Write-Output "R207_STAGED_MOD=$staged"
if($R539TwoNativeModuleTrial) {
  Write-Output "R541_TWO_NATIVE_MODULE_PREFLIGHT_PASS username=$offlineUsername profile=$isolation"
  Write-Output 'R541_NATIVE_CONTROLS=F10_NoJumpDelay,F9_NoHitDelay'
  Write-Output 'R541_INPUT_PROVENANCE=local_inworld_acceptance_required'
}
if(-not $Launch){exit 0}
$quoted=($argsList|ForEach-Object{'"'+[string]$_+'" '}) -join ''
$log=Join-Path $isolation 'r207-forge-stdout.log'
$err=Join-Path $isolation 'r207-forge-stderr.log'
$p=Start-Process -FilePath $java -ArgumentList $quoted -PassThru -RedirectStandardOutput $log -RedirectStandardError $err -WorkingDirectory $isolation
Write-Output "R207_INDEPENDENT_FORGE_STARTED_PID=$($p.Id)"
Write-Output "R207_LOG=$log"
