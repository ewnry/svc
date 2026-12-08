$ErrorActionPreference = 'Stop'
$target = Join-Path $PSScriptRoot '../android/app/libs/libv2ray.aar'
New-Item -ItemType Directory -Force -Path (Split-Path $target) | Out-Null
Invoke-WebRequest 'https://github.com/2dust/AndroidLibXrayLite/releases/download/v26.12.2/libv2ray.aar' -OutFile "$target.download"
$expected = 'dbee918663f4f84d647de39858a0432af0d0f06de8df52145fe4c60e5fd2d9c2'
if ((Get-FileHash "$target.download" -Algorithm SHA256).Hash.ToLowerInvariant() -ne $expected) { throw 'Core checksum mismatch' }
Move-Item -LiteralPath "$target.download" -Destination $target -Force
