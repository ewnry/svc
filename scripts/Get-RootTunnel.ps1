$ErrorActionPreference = 'Stop'
$target = Join-Path $PSScriptRoot '../android/app/src/main/jniLibs/arm64-v8a/libsvc-hev.so'
New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
Invoke-WebRequest 'https://github.com/heiher/hev-socks5-tunnel/releases/download/2.18.0/hev-socks5-tunnel-android-arm64-v8a' -OutFile "$target.download"
$expected = 'c72a245d16b68d27407f22b3110811b30cb18ab3b4fecbff026c0652c7f64281'
if ((Get-FileHash "$target.download" -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Root helper checksum mismatch' }
Move-Item -LiteralPath "$target.download" -Destination $target -Force
