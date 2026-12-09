<div align="center">

<img src="docs/banner.svg" width="100%" alt="SVC — Simple VPN Client" />

<br />
<br />

**VPN и DPI в одном клиенте. Понятное подключение. Material и Glassy.**

[![Release](https://img.shields.io/github/v/release/ewnry/svc?include_prereleases&style=for-the-badge&color=b6cec6&label=SVC)](https://github.com/ewnry/svc/releases)
[![Platform](https://img.shields.io/badge/Android%2013+%20·%20arm64-39485f?style=for-the-badge)](https://github.com/ewnry/svc/releases)
[![Downloads](https://img.shields.io/github/downloads/ewnry/svc/total?style=for-the-badge&color=657b9f)](https://github.com/ewnry/svc/releases)

### [Скачать SVC →](https://github.com/ewnry/svc/releases)

[Возможности](#возможности) · [Быстрый старт](#быстрый-старт) · [Сборка](#сборка) · [Telegram](https://t.me/altwinnery)

</div>

---

**SVC** — Simple VPN Client для собственных подписок и серверов. Рабочее ядро Xray, отдельные интерфейсы Material 3 и Glassy, компактный список серверов и подробные настройки по необходимости. SVC не продаёт VPN-доступ: нужна своя подписка или конфигурация.

## Новое в 0.7.0

- **SDP** — переключение между VPN и DPI нажатием на название приложения.
- Стратегии ByeByeDPI и NetFix; root-стратегии zapret2 показываются после включения root-режима и проверки доступа.
- **TG WS** — локальный прокси для Telegram без root и VPN-интерфейса, постоянная ссылка подключения и встроенная инструкция.
- Настраиваемая проверка сайтов, отдельные результаты по каждому сервису и проверки обычного доступа к VK, Яндексу и Google.
- Группы, избранное, поиск и проверка стратегий в обоих дизайнах.

DPI не меняет внешний IP. Подходящая стратегия зависит от сети; root-запуск zapret2 также требует поддержки NFQUEUE в ядре Android. Проверка веб-страниц не подтверждает работу видео и звонков. Проверка TG WS использует ответ Telegram по MTProto.

## Возможности

| | Что умеет SVC |
| :--- | :--- |
| **Подключение** | Android VPN или root-туннель, постоянное уведомление и управление из шторки |
| **Профили** | Xray JSON, ссылки VLESS / Trojan, base64-подписки и конфигурации WireGuard |
| **Транспорты** | REALITY, TLS, XHTTP, gRPC, WebSocket; Hysteria2 в совместимых JSON-профилях ядра |
| **Серверы** | Подписки отдельно, папки, избранное, поиск, свой порядок, офлайн-флаги |
| **Проверка** | GET / HEAD через прокси, TCP, ICMP и проверка доступа к нескольким сайтам |
| **Маршрутизация** | Полный, авто, обход РФ и белый список; геоданные включены в приложение |
| **Подробный режим** | Свои профили, geoip / geosite по HTTPS, все шесть порядков правил, DNS, MTU, TLS-фрагментация и шумы |
| **Спуфер** | Исходный Android ID или свои сведения устройства и User-Agent для каждой подписки |
| **Язык** | Русский, английский и системный режим |
| **Оформление** | Material 3 / Glassy, готовые стили главного экрана, скругление Glassy, отдельное отключение преломления, обои, прозрачность, акцент и уменьшение движения |

## Быстрый старт

1. Установите **SVC-0.7.0-release.apk** (около 38 МБ) из [Releases](https://github.com/ewnry/svc/releases).
2. Откройте «Серверы», нажмите **+** и добавьте подписку ссылкой или QR.
3. Выберите сервер и режим маршрутизации.
4. Нажмите кнопку подключения и подтвердите системный запрос Android.

Подробные настройки включаются отдельно в настройках. Данные устройства передаются провайдеру при обновлении подписки; поддержка заголовков зависит от провайдера. HWID в SVC — доступный приложению Android ID, он может отличаться от идентификатора другого клиента.

> [!NOTE]
> Android 13+ arm64. Официальная APK подписана отдельным релизным ключом; предусмотрен переход с прежней подписи через промежуточную сборку 0.6.6. Совместимость конкретного протокола зависит от профиля и версии ядра; автоматическое обновление геобаз пока не реализовано.

## Сборка

JDK 21, Android SDK 35, Gradle 8.11.1. Укажите SDK через `ANDROID_HOME` или `android/local.properties`.

```powershell
powershell -File scripts/Get-Core.ps1
powershell -File scripts/Get-RootTunnel.ps1
powershell -File scripts/Get-DpiComponents.ps1
gradle -p android :app:assembleRelease
```

Release включает R8, удаление неиспользуемых ресурсов и сжатую упаковку. Публичная APK дополнительно подписывается релизным ключом с проверенной цепочкой ротации; приватные ключи в репозиторий не входят. Независимые сборки будут иметь свою подпись.

`Get-Core.ps1` загружает закреплённый AAR AndroidLibXrayLite и проверяет SHA-256. Файл ядра не хранится в Git. Подписки, ключи серверов и данные телефона не включены в репозиторий.

`Get-DpiComponents.ps1` извлекает закреплённые ARM64-компоненты из официальной APK и проверяет её SHA-256. Для сборки нативных компонентов из исходников см. [native](native/README.md) и [источники DPI](android/app/src/main/assets/DPI-SOURCES.json).

## Компоненты

- `android/app/` — Kotlin / Jetpack Compose и обвязка Android VpnService.
- `android/backdrop/` — рендеринг Glassy (Apache 2.0).
- [AndroidLibXrayLite v26.12.2](https://github.com/2dust/AndroidLibXrayLite/tree/v26.12.2) — LGPL 3.0; исходники и инструкции сборки доступны у автора.
- [ByeDPI](https://github.com/hufrea/byedpi), [ByeByeDPI](https://github.com/romanvht/ByeByeDPI), [NetFix](https://github.com/rupleide/NetFixMobile) и [zapret2](https://github.com/bol-van/zapret2) — компоненты и каталоги SDP; лицензии включены в assets/licenses.
- [TG WS Proxy Rust](https://github.com/valnesfjord/tg-ws-proxy-rs) — MIT; адаптер SVC находится в native/tgws.
- [Xray-core](https://github.com/XTLS/Xray-core) — ядро сетевых протоколов.
- [Источники геоданных](android/app/src/main/assets/ROUTING-PROFILES-SOURCES.json).
- [Лицензии шрифтов, иконок и интерфейса](android/app/src/main/assets/licenses/NOTICE.txt).

Glassy использует открытые Cupertino Icons. SF Symbols и шрифты Apple не включены. Лицензии сторонних компонентов сохранены в исходниках.


## Обновления

Текущая SVC читает [info-release.txt](info-release.txt). [info-current.txt](info-current.txt) сохранён для перехода прежних версий на релизную подпись; старый пакет использует [info.txt](info.txt): версия, последний ченджлог, URL release APK, размер и SHA-256. Автопроверка — при запуске и возвращении в приложение, не чаще раза в шесть часов; доступна ручная проверка. После согласия APK скачивается, проверяются хеш, версия, пакет и подпись. Установку подтверждает системный установщик Android. Подписки и настройки сохраняются при совместимой подписи.

Сначала загрузите APK в GitHub Release, затем обновите info-release.txt. Не заменяйте промежуточные info-current.txt и info.txt обычным релизом. Сгенерировать файл можно скриптом:

```powershell
python scripts/Write-UpdateInfo.py --apk SVC-0.7.0-release.apk --code 19 --version 0.7.0 --tag v0.7.0 --changelog changes.txt
```

Для первого перехода с версий до 0.3.2 APK нужно установить вручную: в старых сборках ещё нет проверки обновлений.


## Переход на постоянный пакет

Основная установка теперь использует `dev.ewnry.svc`. Если установлена `dev.mobilevpn.preview`, обновите её до **SVC-0.6.0-migration.apk**, затем установите **SVC-0.7.0-release.apk**. Новая SVC предложит перенос подписок, серверов, папок, правил, оформления, языка и идентификатора устройства. Подписки расшифровывает старый пакет, а новый повторно шифрует их своим ключом Android Keystore. Передача разрешена только пакету `dev.ewnry.svc` с той же подписью. Прежняя установка сохраняется до подтверждения удаления.

Автообновление выполняет те же два шага: `info.txt` ведёт старые версии к промежуточной сборке, `info-current.txt` — к промежуточному обновлению подписи, затем `info-release.txt` — к актуальному релизу. Установку и удаление подтверждает Android. Для нового пакета нужно отдельно разрешить root в менеджере root; разрешение обычного Android VPN также выдаётся отдельно.

## Root-режим

Root-режим создаёт `svcroot0` через [hev-socks5-tunnel 2.18.0](https://github.com/heiher/hev-socks5-tunnel/tree/2.18.0) (MIT), а текущий Xray обрабатывает протоколы и маршрутизацию через локальный SOCKS5 с временной аутентификацией. Требуются `su`, TUN, IPv4/IPv6 policy routing и iptables/ip6tables. Отдельные цепочки SVC и таблица 51888 удаляются при остановке, ошибке, гибели приложения или helper-процесса. Локальные адреса остаются доступны. Постоянные правила firewall и настройки DNS Android не перезаписываются.

Системная VPN-сеть Android при root-подключении не создаётся. Это не гарантирует, что сторонний сервис не распознает VPN по внешнему IP или другим признакам. При аварии правила удаляются и возвращается обычная сеть; это восстановление связи, не kill switch.

Проверено на Android 16 / KernelSU: HTTPS IPv4 и IPv6 из внешнего процесса, отсутствие Android VPN transport, аварийное завершение helper и очистка правил, затем подключение/отключение обычного Android VPN. Совместимость с другими прошивками и root-менеджерами требует проверки.
