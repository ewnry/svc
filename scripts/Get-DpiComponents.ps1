param([string]$ApkPath)
$ErrorActionPreference='Stop'
$expected='7b8a2a2e3079406720a6eeb6b91f792914ffa8a946caf8ef3e91c3c5f5f9f711'
if(!$ApkPath){
 $ApkPath=Join-Path $env:TEMP 'SVC-0.7.0-release.apk'
 if(!(Test-Path -LiteralPath $ApkPath)){
  Invoke-WebRequest 'https://github.com/ewnry/svc/releases/download/v0.7.0/SVC-0.7.0-release.apk' -OutFile $ApkPath
 }
}
$ApkPath=(Resolve-Path -LiteralPath $ApkPath).Path
if((Get-FileHash -LiteralPath $ApkPath -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected){throw 'DPI source APK checksum mismatch'}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$target=Join-Path $PSScriptRoot '../android/app/src/main/jniLibs/arm64-v8a'
New-Item -ItemType Directory -Force -Path $target | Out-Null
$zip=[IO.Compression.ZipFile]::OpenRead($ApkPath)
try{
 foreach($name in @('libsvc-byedpi.so','libsvc-nfqws2.so','libsvc-quic.so','libsvc-tgws.so')){
  $entry=$zip.GetEntry('lib/arm64-v8a/'+$name)
  if(!$entry){throw "Missing DPI component: $name"}
  $inputStream=$entry.Open()
  $outputStream=[IO.File]::Create((Join-Path $target $name))
  try{$inputStream.CopyTo($outputStream)}finally{$outputStream.Dispose();$inputStream.Dispose()}
 }
}finally{$zip.Dispose()}
Write-Output 'Verified SDP ARM64 components extracted. See native/README.md for source builds.'
