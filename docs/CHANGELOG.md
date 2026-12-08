# SVC 0.6.3

- Исправлено прямое подключение к российским сайтам на Wi-Fi без нативного IPv6, в том числе при сохранённом IPv6-адресе и доступном имени TLS/SNI.
- Переключатели IPv4 и IPv6 под режимами маршрутизации; оба включены по умолчанию.
- Изменения маршрутизации и сетевых настроек применяются перезапуском действующего туннеля.
- Настройка доступа к локальной сети работает и в полном режиме.
- Общий переключатель использует компонент RPC в Glassy и Material 3 в Material.

Проверено: полный режим → обход РФ → полный режим; HTTPS к ya.ru, yandex.ru и dzen.ru; запрос к сохранённому IPv6-адресу с TLS/SNI; экран маршрутизации в обоих стилях и светлой/тёмной теме. Повторная проверка в браузере пользователя ещё не подтверждена.

# SVC 0.3.1

- Full-resolution raster cache for the static blurred wallpaper; live control refraction retained.
- Standard blurred content surfaces avoid redundant per-card lens, shadow and highlight passes.
- Glassy anchored menus ported from RPC; separate loading indicators and corrected control icons.
- Notification shows server, HTTPS delay through VPN, elapsed time, check and disconnect actions. Automatic checks every 20 seconds after completion.
- Service-owned server switching and reconnect after a default-network change, with a second HTTPS check endpoint.
- Actual diagnostics replace placeholder actions; network availability and blocked-state handling corrected.

## Validation

Device debug-build transition stress test: Glassy median frame duration improved from about 34 ms to 20 ms; p95 from about 71 ms to 50 ms. Material median about 10 ms. This is not a stable 60 FPS guarantee or an isolated benchmark.

On-device checks passed: default-network and LTE multi-site internet probes, notification refresh/actions/disconnect, switch to another reachable live server, simulated network-change recovery. Earlier RF routing test confirmed Russian-site direct traffic and different proxy egress for an external-IP endpoint. Physical Wi-Fi/LTE handover and all operator restrictions are not comprehensively verified.


## Optimized release APK

30,706,863 bytes (30.7 MB), down from 120,212,004 bytes (74.5% smaller). R8 code shrinking, resource shrinking, compressed DEX and native libraries. AGP 8.10.1 for Kotlin 2.2 compatibility. Same preview signing certificate for in-place upgrades; application is not debuggable. No private signing keys are included.

PackagedReleaseRunner passed on the installed optimized APK: native VPN startup, HTTPS health delay, notification check and disconnect. Use this framework-only runner for minified APKs; the other instrumentation runners exercise internal APIs in debug builds.


# SVC 0.4.0

- Dedicated Spoofer in regular settings, separate interface/language/application groups.
- Custom subscription User-Agent and per-subscription device identity. No branded provider-agent preset.
- Sing-box catalog import into Xray: VLESS/REALITY, Trojan, Hysteria2/Salamander, Shadowsocks and automatic groups. Individual Hysteria2 links supported.
- Setting values use compact badges. Provider server names stay intact; hold a long name to scroll it, drag the flag to reorder.
- Russian and English app copy, notifications and quick-settings states; per-app/system language selection.
- Offline installed release notes and refresh of stale update metadata after application upgrades.
- Subscription errors distinguish HTML, unsupported protocols, HTTP responses and timeouts.

Validation: full private Quattro fixture parsed into 703 selectable profiles including 11 explicitly named REALITY. Native config and actual HTTPS proxy checks passed for a named REALITY node and Hysteria2. Per-subscription User-Agent/device isolation passed. Ten English screens captured across Material and Glassy; English/Russian switching and dynamic labels passed. Provider server names, user-created content and provider-authored messages retain their original language.


# SVC 0.4.0

- Dedicated Spoofer in regular settings, separate interface/language/application groups.
- Custom subscription User-Agent and per-subscription device identity. No branded provider-agent preset.
- Sing-box catalog import into Xray: VLESS/REALITY, Trojan, Hysteria2/Salamander, Shadowsocks and automatic groups. Individual Hysteria2 links supported.
- Setting values use compact badges. Provider server names stay intact; hold a long name to scroll it, drag the flag to reorder.
- Russian and English app copy, notifications and quick-settings states; per-app/system language selection.
- Offline installed release notes and refresh of stale update metadata after application upgrades.
- Subscription errors distinguish HTML, unsupported protocols, HTTP responses and timeouts.

Validation: full private Quattro fixture parsed into 703 selectable profiles including 11 explicitly named REALITY. Native config and actual HTTPS proxy checks passed for a named REALITY node and Hysteria2. Per-subscription User-Agent/device isolation passed. Ten English screens captured across Material and Glassy; English/Russian switching and dynamic labels passed. Provider server names, user-created content and provider-authored messages retain their original language.


# SVC 0.4.0

- Dedicated Spoofer in regular settings, separate interface/language/application groups.
- Custom subscription User-Agent and per-subscription device identity. No branded provider-agent preset.
- Sing-box catalog import into Xray: VLESS/REALITY, Trojan, Hysteria2/Salamander, Shadowsocks and automatic groups. Individual Hysteria2 links supported.
- Setting values use compact badges. Provider server names stay intact; hold a long name to scroll it, drag the flag to reorder.
- Russian and English app copy, notifications and quick-settings states; per-app/system language selection.
- Offline installed release notes and refresh of stale update metadata after application upgrades.
- Subscription errors distinguish HTML, unsupported protocols, HTTP responses and timeouts.

Validation: full private Quattro fixture parsed into 703 selectable profiles including 11 explicitly named REALITY. Native config and actual HTTPS proxy checks passed for a named REALITY node and Hysteria2. Per-subscription User-Agent/device isolation passed. Ten English screens captured across Material and Glassy; English/Russian switching and dynamic labels passed. Provider server names, user-created content and provider-authored messages retain their original language.


# SVC 0.5.0

- Three curated Material home layouts: Classic, Orbit and Compact. Two Glassy layouts: Classic and Floating.
- Finished layouts replace separate button-shape and server-position options. The server card stays above navigation, including Material Compact.
- Full previews use the actual screen components; style choices are saved independently for Material and Glassy.
- Removed heavy preview label backgrounds in Glassy and corrected connected preview states, status icons and selection indicators.
- Horizontal layouts keep connection controls visible; compact layouts group time and latency with the connect button.
- Added the Fallback qualifier to the alternate Google probe endpoint.

Validation: isolated on-device visual audit across light/dark themes, four connection states, narrow screens with larger text, and constrained landscape layouts. Removed-style fallback and independent style persistence checked. These are UI simulations, not additional VPN/network compatibility claims.


# SVC 0.5.1

- Glassy corner rounding with three presets, a continuous slider and live home preview. Default preserves the existing design.
- Consistent outlines for glass buttons, server cards, settings groups, fields, menus, alerts and the dock. Toggle/slider thumbs and service assets retain their functional shapes.
- Wider edge refraction on glass controls, following their actual corner geometry. Settings content groups retain standard blur; Material shapes remain unchanged.
- Live corner changes avoid preference writes until the slider is released.

Validation: 42 isolated on-device Glassy captures across light/dark themes, three rounding values, both home layouts, settings, menus, dialogs and forms. Persistence and unchanged Material shapes verified. Shape remains CornerBasedShape for the lens shader; repeated transformation does not scale corners twice. No claim of native Apple rendering or measured FPS parity.


# SVC 0.6.1 / migration bridge 0.6.0

- Root-backed TUN using pinned HEV 2.18.0 arm64 helper and the existing Xray routing/protocol core. Temporary loopback SOCKS5 authentication; dedicated IPv4/IPv6 policy routes and mangle chains.
- Session cleanup on stop, cancellation, startup failure, application death or helper death. No global firewall flush or persistent DNS changes. LAN addresses bypass the root tunnel.
- Permanent application ID `dev.ewnry.svc`. Same-signer migration provider transfers decrypted subscription data into the new package's Keystore plus preferences, folders, appearance, custom geo datasets, wallpaper, language and stable device identity.
- Old updater receives 0.6.0 under the old package through info.txt; bridge/current clients use info-current.txt for 0.6.1. Android confirms installation and old-package removal.
- Independent Glassy edge-refraction switch and strength page. Turning off the lens retains cached blur/transparency, including navigation and interactive controls.

Validation: root connection without Android VPN transport; external IPv4 HTTPS 204 and IPv6 HTTPS 200; helper-death cleanup; normal Android VPN start/stop regression. Migration restored 703 profiles, encrypted links, selected server and all copied preferences. Edge toggle persisted and blur stayed enabled across 8 light/dark screenshots. No measured FPS claim or universal root-manager compatibility claim.


# SVC 0.6.2

- About page with version, Telegram @altwinnery and ewnry/svc GitHub links in Material and Glassy.
- Traffic label reads “Used … of …”, e.g. 250 GB of 1.8 TB.
- Remaining traffic bar replaces the redundant subscription-refresh hint. Traffic units scale by 1000 from bytes up to TB and above, preserving up to two fractional digits without rounding values up to the next unit.
- Unlimited-traffic subscriptions with expiry use a decreasing time bar anchored to the saved first observation or detected renewal. No unknown start date is inferred; subscriptions with missing metadata show no fabricated progress.
- Remaining days use ceiling for partial days; overused quotas clamp at zero. Time anchors persist across refreshes and restarts.

Validation: unit-boundary formatting, quota/expiry/no-data fractions and saved time anchors; 8 Material/Glassy light/dark About and allowance screenshots.
