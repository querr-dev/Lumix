# Lumix

Бесплатный open-source VPN-клиент в стиле Material 3 Expressive для Android, Android TV, Windows, macOS и Linux (Beta). Работает на ядрах `sing-box` и `Xray` с поддержкой `VLESS REALITY / XHTTP`, `Hysteria 2`, `TUIC` и `WireGuard`.

<p align="center">
  <a href="https://querr-dev.github.io/Lumix/"><b>Открыть сайт</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/querr-dev/Lumix/releases/latest">Скачать последний релиз</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_dev">Telegram</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_support_bot">Поддержка</a>
  &nbsp;·&nbsp;
  <a href="README.en.md">English</a>
</p>

<p align="center"><a href="https://github.com/querr-dev/Lumix/stargazers"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/star-badge-dark.svg"><img src="docs/assets/star-badge-light.svg" width="680" alt="Поставить звезду Lumix на GitHub"></picture></a></p>

<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/hero-dark.svg"><img src="docs/assets/hero-light.svg" width="100%" alt="Lumix — Material 3 Expressive VPN-клиент"></picture>

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/platforms-dark.svg"><img src="docs/assets/platforms-light.svg" width="100%" alt="Платформы Lumix: Android, Android TV, Windows, macOS, Linux"></picture>

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/features-dark.svg"><img src="docs/assets/features-light.svg" width="100%" alt="Возможности Lumix"></picture>

<sub>Интерфейс карточек автоматически подстраивается под светлую или тёмную тему GitHub.</sub>

</div>

## О предупреждениях при установке

Это стандартные системные уведомления для приложений, которые распространяются напрямую через GitHub (без платного сертификата Apple и вне Google Play). Исходный код Lumix полностью открыт под лицензией **GPL-3.0**, а контрольные суммы **SHA-256** для каждого файла доступны в [`update.json`](update.json) и на странице релиза.

- **macOS (Gatekeeper):** если система пишет *«Apple не удалось подтвердить, что файл Lumix не содержит вредоносного ПО»*:
  1. Нажмите **«Готово»**.
  2. Откройте **Системные настройки → Конфиденциальность и безопасность** и нажмите **«Всё равно открыть»**.
  3. Либо выполните в Терминале:
     ```bash
     sudo xattr -rd com.apple.quarantine /Applications/Lumix.app
     ```
- **Android (Google Play Protect):** при появлении предупреждения при установке APK нажмите **«Подробнее» → «Всё равно установить»**.

## Возможности

- **Единый интерфейс на всех устройствах** — плавные пружинные анимации Material 3 Expressive, морфинг-кнопка подключения, живая волна трафика и мгновенный отклик.
- **Протоколы:** `VLESS` (`REALITY`, `TLS`, `WebSocket`, `gRPC`, `HTTPUpgrade`, `XHTTP` / `SplitHTTP`), `Hysteria 2` / `Hysteria`, `TUIC`, `Trojan`, `VMess`, `Shadowsocks`, `WireGuard` (ссылки и `.conf`), `SOCKS5`, `HTTP(S)`.
- **Подписки:** остаток и лимит трафика, дата окончания, описание и кнопки от провайдера, передача `HWID` (можно отключить), переименование подписок, фоновое автообновление.
- **Умный пинг и автовыбор:** реальный замер задержки (TCP и прокси URL-test), автофильтр LTE/специальных маршрутов, ручное исключение любого сервера.
- **Гибкая маршрутизация:** *Весь трафик*, *Обход РФ и LAN*, *Приложения* (раздельное туннелирование на Android и по `.exe` на Windows).
- **Автообновления:** лёгкий манифест `update.json` с проверкой `SHA-256`, скачиванием внутри приложения и установкой в один клик.

## Платформы

| Платформа | Файл | Особенности |
| --- | --- | --- |
| **Android** (8.0+) | `Lumix-<версия>-release.apk` | `arm64-v8a` / `armeabi-v7a`, QR-сканер, плитка в шторке, раздельное туннелирование по приложениям |
| **Android TV** (7.0+) | `LumixTV-<версия>-release.apk` | Облегчённая сборка `armeabi-v7a`, управление с пульта (D-pad), перенос подписки по QR-коду |
| **Windows** (10/11 x64) | `Lumix-Windows-Setup.exe` | Ядра `sing-box` и `Xray (Beta)`, системный прокси и `Wintun` TUN, трей, `Ctrl+K` / `Ctrl+P` / `Ctrl+R` |
| **macOS** (12.0+) | `Lumix-macOS-x64.dmg` | Системный прокси и `utun` TUN, `lumix://`, QR-перенос, Apple Shortcuts, `⌘K` / `⌘P` / `⌘R` |
| **Linux** (Beta) | `Lumix-Linux-x64.tar.gz` | Arch / CachyOS · KDE Plasma, Wayland / XWayland, акцент Monet из KDE, TUN (`/dev/net/tun`). [Инструкция](README_LINUX.md) |

## Кастомизация

В разделе **«Настройки → Темы и обои»** доступны:

- **Material You Expressive и классический стиль** — системная, тёмная и светлая темы, отдельный переключатель **«Динамические цвета (Monet)»**.
- **Конструктор тем** — 2D HSV-палитра, быстрые пресеты, живой предпросмотр главного экрана, экспорт и импорт в `.json`.
- **Обои внутри приложения** — глобально или для конкретной темы, с регулировкой затемнения.
- **Смена иконки на Android** — 4 встроенных тёмных значка и отдельный переключатель **Monet** для иконки.

## Благодарности

- **[SagerNet / nekohasekai](https://github.com/SagerNet/sing-box)** — ядро `sing-box`.
- **[Project X / XTLS](https://github.com/XTLS/Xray-core)** — движок `Xray-core` и протоколы `VLESS`, `REALITY`, `XHTTP`.
- **[Hiddify](https://github.com/hiddify)** — открытые наработки по интеграции `libbox` на Android.
- **[WireGuard Project](https://www.wintun.net/)** — драйвер виртуального интерфейса `Wintun` для Windows.

## Поддержать проект

- **DonationAlerts:** [donationalerts.com/r/querrka](https://www.donationalerts.com/r/querrka)
- Поставьте звезду ⭐ репозиторию на [GitHub](https://github.com/querr-dev/Lumix), чтобы о проекте узнало больше людей.

## Лицензия

Copyright © 2026 **[Querr](https://github.com/querr-dev)**. Распространяется под лицензией **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.
