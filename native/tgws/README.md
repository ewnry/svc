# SVC Telegram WebSocket proxy adapter

The MIT-licensed network core is `valnesfjord/tg-ws-proxy-rs` 2.8.2, pinned at `02a82961a4588882f8604f50df781e5918997c32`.
`main.rs` embeds its public server/check APIs. The listener test sends MTProto
`req_pq_multi` and verifies `resPQ`; it avoids separately testing every fallback
before testing the served route. The upstream transport and TLS validation are unchanged.

To rebuild for Android ARM64:

1. Clone the upstream repository at the pinned revision into `work/tg-ws-proxy-rs`.
2. Copy `main.rs` to its `src/bin/svc-tgws.rs`.
3. Install Rust's `aarch64-linux-android` target and Android NDK r27c.
4. Set `CARGO_TARGET_AARCH64_LINUX_ANDROID_LINKER` and `CC_aarch64_linux_android`
   to `aarch64-linux-android33-clang`, and `AR_aarch64_linux_android` to `llvm-ar`.
5. Set `RUSTFLAGS=-C link-arg=-Wl,-z,max-page-size=16384` and run
   `cargo build --locked --release --target aarch64-linux-android --bin svc-tgws`.
6. Copy the executable to `app/src/main/jniLibs/arm64-v8a/libsvc-tgws.so`, verify
   16 KB ELF load-segment alignment, and update its pinned SHA-256 in
   `TgWsSession.kt` and `DPI-SOURCES.json`.

SVC binds only `127.0.0.1:21443`, keeps a per-install random MTProto secret in
private app storage, and opens a standard `tg://proxy` link. No root or Android
VPN interface is used. The managed child exits when the app/session dies.
Upstream and transitive notices are bundled under `assets/licenses`.
