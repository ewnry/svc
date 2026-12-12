$ErrorActionPreference = 'Stop'
$target = Join-Path $PSScriptRoot '../android/app/src/main/jniLibs/arm64-v8a/libsvc-hev.so'
New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
Invoke-WebRequest 'https://github.com/heiher/hev-socks5-tunnel/releases/download/2.21.0/hev-socks5-tunnel-android-arm64-v8a' -OutFile "$target.download"
$expected = '98d86dd1624552ae85a6430245f7a5b78818591f9a3444c85a9892d9e0960382'
if ((Get-FileHash "$target.download" -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Root helper checksum mismatch' }
Move-Item -LiteralPath "$target.download" -Destination $target -Force
