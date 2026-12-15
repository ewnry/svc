# Changelog

## 0.7.13

- Новый стиль HyperOS: плиточная главная, график трафика, плавающий док и собственные настройки оформления.
- В HyperOS: карточки подписок, папки, поиск, фильтры, сортировка и ручной замер пинга.
- Улучшен редактор папок: поиск, фильтр по подписке и просмотр выбранных серверов. В Nothing добавлено управление подписками.

## 0.7.12

- Плавные доки Nothing и свайпы в двух вариантах, анимация пинга, обновлённое меню сервера и точечные флаги без подложки.

- Четыре варианта нижней панели Nothing с предпросмотром.
- Повторная загрузка обновления после отмены не требует перезапуска.

- Ченджлог в разделе «Обновления» теперь загружается с GitHub. Без сети используются сохранённые заметки.

## 0.7.11

- Новый стиль Nothing: глобус, слайдер подключения, пиксельные флаги и живые превью.
- Главная Material 3 Expressive и шрифты по умолчанию для каждого стиля.
- Автовыбор с сохранением топ-30, проверкой новых узлов и запасных.
- Глобус Nothing до подключения запрашивает примерную локацию через ipwho.is; координаты на диск не сохраняются.

## 0.7.2

- Добавлены отдельные серверы: однострочные ключи и ручные параметры HTTP/HTTPS, SOCKS5, VLESS, VMess, Trojan, Shadowsocks и Hysteria2.
- Название и ссылку подписки можно изменить; папки, избранное и выбранный сервер сохраняются. Результаты проверки серверов остаются актуальными пять минут.
- Раздача через HTTP/SOCKS5 в Wi-Fi или точке доступа: пароль, список обращений клиентов и блокировка по IP. При доступном root предусмотрена раздача через шлюз телефона.
- SVC делает до трёх попыток проверки соединения независимо от пинга; ошибки DNS, порта, авторизации, TLS и профиля показываются отдельно, когда причина известна.
- Общие панели SVC и SDP, компактный режим по умолчанию и выбор режима панели. Исправлена реакция на быстрые свайпы.
- Исправлены слои и материал меню Glassy, морф поиска, края ленты папок и анимации окон. Средняя оптимизация стала стартовой; сохранённый уровень не меняется.
- Добавлены библиотека обоев с GIF/видео, импорт собственных шрифтов, наборы Inter и Onest.
- Упорядочены настройки, выбор языка доступен на месте, локальная сеть перенесена в маршрутизацию.
- HEV обновлён до 2.21.0, zapret2 — до 1.0.8 с соответствующими Lua-модулями.

### English

- Added standalone servers: single-line keys and manual HTTP/HTTPS, SOCKS5, VLESS, VMess, Trojan, Shadowsocks and Hysteria2 settings.
- Edit subscription names and URLs while preserving folders, favorites and the selected server. Server check results are cached for five minutes.
- Share via authenticated HTTP/SOCKS5 on Wi-Fi or a hotspot, with session client observations and IP blocking. Root gateway sharing is available when root access permits.
- Up to three startup connection checks regardless of saved ping results; distinct DNS, port, authentication, TLS and profile errors when the cause is known.
- Shared SVC/SDP toolbars, compact by default with selectable modes. Fixed fast-swipe handling.
- Fixed Glassy menu layers and materials, search morphing, folder edge fades and modal animations. Medium optimization is now the initial setting; saved levels are preserved.
- Added a wallpaper library with GIF/video, custom font imports, and Inter/Onest families.
- Reorganized settings, inline language selection, and local-network control under Routing.
- Updated HEV to 2.21.0 and zapret2 to 1.0.8 with matching Lua modules.

## 0.7.1

- Раздельное туннелирование: приложения и сайты через VPN, напрямую или с блокировкой.
- Kill switch при сбое обычного VPN и переход к системной защите Android.
- Quad9, OpenDNS и фильтрующие профили Cloudflare; DoH и DoT.
- Новая оптика Glassy, шесть материалов, отдельная ширина края и три уровня оптимизации.
- Плавающий док с отдельной кнопкой настроек и liquid-переходами; компактная карточка сервера.
- Исправлена шкала blur. «Меньше движения» оставлено только в оформлении. Новые настройки переведены на русский и английский.

### English

- Split tunneling: apps and websites through VPN, directly or blocked.
- Normal VPN failure kill switch and a shortcut to Android lockdown protection.
- Quad9, OpenDNS and filtering Cloudflare profiles; DoH and DoT.
- New Glassy optics, six materials, independent edge width and three optimization levels.
- Floating dock with a separate settings button and liquid transitions; compact server card.
- Fine blur scale. Reduce Motion is now only in Appearance. New settings are available in Russian and English.
