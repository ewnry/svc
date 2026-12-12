# SDP native components

All executables target Android ARM64/Bionic, not Linux/musl. Load segments use
16 KB alignment for Android 16. The exact upstream revisions, archive hashes,
component hashes, and licenses are listed in
[`DPI-SOURCES.json`](../android/app/src/main/assets/DPI-SOURCES.json).

- **ByeDPI**: clone the pinned MIT core from ByeByeDPI's `app/src/main/cpp/byedpi`.
  Build `packets.c main.c conev.c proxy.c desync.c mpool.c extend.c` with NDK r27c
  clang, target `aarch64-linux-android33`, `-std=c99 -D_DEFAULT_SOURCE -O2 -fPIE
  -pie -Wl,-z,max-page-size=16384`. Output: `libsvc-byedpi.so`.
- **zapret2**: `nfqws2` from the pinned upstream Android/ARM64 v1.0.8 release.
  Verify the upstream archive and component hashes before extracting. Output:
  `libsvc-nfqws2.so`. Lua modules, presets and their source notices are bundled
  under `android/app/src/main/assets/dpi-root` and `assets/licenses`.
- **HTTP/3 probe**: source in `quic-probe`; Go 1.27.5, `GOOS=android`,
  `GOARCH=arm64`, `CGO_ENABLED=1`, NDK clang for Android 33. Build with
  `-buildmode=pie -trimpath -ldflags '-s -w -linkmode=external
  -extldflags=-Wl,-z,max-page-size=16384'`. Output: `libsvc-quic.so`.
- **Telegram WebSocket proxy**: see [`tgws/README.md`](tgws/README.md). Output:
  `libsvc-tgws.so`.

Place outputs under `android/app/src/main/jniLibs/arm64-v8a`. Rebuilding with a
different compiler or build path may change binary hashes: update the matching
pins in the Kotlin session classes and the provenance manifest after auditing
the rebuilt components. Native code is not downloaded/executed dynamically by
the installed client.

Alternatively, `scripts/Get-DpiComponents.ps1` verifies the published 0.7.2 APK
and extracts the four pinned components. The Xray AAR and root TUN helper use
`Get-Core.ps1` and `Get-RootTunnel.ps1` respectively.
