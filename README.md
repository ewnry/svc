<div align="center">

<img src="docs/banner.svg" width="100%" alt="SVC — Simple VPN Client" />

<br />
<br />

**Свои подписки. Понятное подключение. Два самостоятельных дизайна.**

[![Release](https://img.shields.io/github/v/release/ewnry/svc?include_prereleases&style=for-the-badge&color=b6cec6&label=SVC)](https://github.com/ewnry/svc/releases)
[![Platform](https://img.shields.io/badge/Android%2013+%20·%20arm64-39485f?style=for-the-badge)](https://github.com/ewnry/svc/releases)
[![Downloads](https://img.shields.io/github/downloads/ewnry/svc/total?style=for-the-badge&color=657b9f)](https://github.com/ewnry/svc/releases)

### [Скачать SVC →](https://github.com/ewnry/svc/releases)

[Возможности](#возможности) · [Быстрый старт](#быстрый-старт) · [Сборка](#сборка) · [Компоненты](#компоненты)

</div>

---

**SVC** — Simple VPN Client для собственных подписок и серверов. Рабочее ядро Xray, отдельные интерфейсы Material 3 и Glassy, компактный список серверов и подробные настройки по необходимости. SVC не продаёт VPN-доступ: нужна своя подписка или конфигурация.

## Возможности

| | Что умеет SVC |
| :--- | :--- |
| **Подключение** | Android VPN, постоянное уведомление, подключение и отключение из шторки |
| **Профили** | Xray JSON, ссылки VLESS / Trojan, base64-подписки и конфигурации WireGuard |
| **Транспорты** | REALITY, TLS, XHTTP, gRPC, WebSocket; Hysteria2 в совместимых JSON-профилях ядра |
| **Серверы** | Подписки отдельно, папки, избранное, поиск, свой порядок, офлайн-флаги |
| **Проверка** | GET / HEAD через прокси, TCP, ICMP и проверка доступа к нескольким сайтам |
| **Маршрутизация** | Полный, авто, обход РФ и белый список; геоданные включены в приложение |
| **Подробный режим** | Свои профили, geoip / geosite по HTTPS, все шесть порядков правил, DNS, MTU, TLS-фрагментация и шумы |
| **Спуфер** | Исходный Android ID или свои сведения устройства и User-Agent для каждой подписки |
| **Язык** | Русский, английский и системный режим |
| **Оформление** | Material 3 / Glassy, готовые стили главного экрана, скругление Glassy, обои, прозрачность, акцент и уменьшение движения |

## Быстрый старт

1. Установите **SVC-0.5.1-release.apk** (около 31 МБ) из [Releases](https://github.com/ewnry/svc/releases).
2. Откройте «Серверы», нажмите **+** и добавьте подписку ссылкой или QR.
3. Выберите сервер и режим маршрутизации.
4. Нажмите кнопку подключения и подтвердите системный запрос Android.

Подробные настройки включаются отдельно в настройках. Данные устройства передаются провайдеру при обновлении подписки; поддержка заголовков зависит от провайдера. HWID в SVC — доступный приложению Android ID, он может отличаться от идентификатора другого клиента.

> [!NOTE]
> Это предварительная сборка для Android 13+ arm64, подписанная отладочным ключом. Root-подключение ещё не реализовано. Совместимость конкретного протокола зависит от профиля и версии ядра; автоматическое обновление геобаз пока не реализовано.

## Сборка

JDK 21, Android SDK 35, Gradle 8.11.1. Укажите SDK через `ANDROID_HOME` или `android/local.properties`.

```powershell
powershell -File scripts/Get-Core.ps1
gradle -p android :app:assembleRelease
```

Release включает R8, удаление неиспользуемых ресурсов и сжатую упаковку. Для совместимости с установленной preview-версией используется существующий локальный ключ подписи; приватные ключи в репозиторий не входят. Независимые сборки будут иметь свою подпись.

`Get-Core.ps1` загружает закреплённый AAR AndroidLibXrayLite и проверяет SHA-256. Файл ядра не хранится в Git. Подписки, ключи серверов и данные телефона не включены в репозиторий.

## Компоненты

- `android/app/` — Kotlin / Jetpack Compose и обвязка Android VpnService.
- `android/backdrop/` — рендеринг Glassy (Apache 2.0).
- [AndroidLibXrayLite v26.12.2](https://github.com/2dust/AndroidLibXrayLite/tree/v26.12.2) — LGPL 3.0; исходники и инструкции сборки доступны у автора.
- [Xray-core](https://github.com/XTLS/Xray-core) — ядро сетевых протоколов.
- [Источники геоданных](android/app/src/main/assets/ROUTING-PROFILES-SOURCES.json).
- [Лицензии шрифтов, иконок и интерфейса](android/app/src/main/assets/licenses/NOTICE.txt).

Glassy использует открытые Cupertino Icons. SF Symbols и шрифты Apple не включены. Лицензии сторонних компонентов сохранены в исходниках.


## Обновления

Клиент читает [info.txt](info.txt): версия, последний ченджлог, URL release APK, размер и SHA-256. Автопроверка — при запуске и возвращении в приложение, не чаще раза в шесть часов; доступна ручная проверка. После согласия APK скачивается, проверяются хеш, версия, пакет и подпись. Установку подтверждает системный установщик Android. Подписки и настройки сохраняются при совместимой подписи.

Сначала загрузите APK в GitHub Release, затем обновите info.txt. Сгенерировать файл можно скриптом:

```powershell
python scripts/Write-UpdateInfo.py --apk SVC-0.5.1-release.apk --code 10 --version 0.5.1 --tag v0.5.1-preview --changelog changes.txt
```

Для первого перехода с версий до 0.3.2 APK нужно установить вручную: в старых сборках ещё нет проверки обновлений.
