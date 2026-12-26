# Lumix

Бесплатный open-source VPN-клиент в стиле Material 3 Expressive для Android, Android TV, Windows, macOS и Linux (Beta). Работает на ядрах `sing-box` и `Xray`.

<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-hero-dark.svg"><img src="docs/assets/lumix-hero-light.svg" width="100%" alt="Lumix — VPN-клиент нового поколения"></picture>

<br />

<p>
<a href="https://github.com/querr-dev/Lumix/releases/download/v2.1.1/Lumix-2.1.1-release.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-android-dark.svg"><img src="docs/assets/lumix-plat-android-light.svg" width="19%" alt="Скачать Lumix для Android"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/download/v2.1.1/LumixTV-2.1.1-release.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-tv-dark.svg"><img src="docs/assets/lumix-plat-tv-light.svg" width="19%" alt="Скачать Lumix для Android TV"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-Windows-Setup.exe"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-windows-dark.svg"><img src="docs/assets/lumix-plat-windows-light.svg" width="19%" alt="Скачать Lumix для Windows"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-macOS-x64.dmg"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-macos-dark.svg"><img src="docs/assets/lumix-plat-macos-light.svg" width="19%" alt="Скачать Lumix для macOS"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-Linux-x64.tar.gz"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-linux-dark.svg"><img src="docs/assets/lumix-plat-linux-light.svg" width="19%" alt="Скачать Lumix для Linux (Beta)"></picture></a>
</p>

<br />

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-features-dark.svg"><img src="docs/assets/lumix-features-light.svg" width="100%" alt="Ключевые особенности Lumix"></picture>

<p>
  <a href="https://querr-dev.github.io/Lumix/"><b>Сайт</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/querr-dev/Lumix/releases/latest">Релизы</a>
  &nbsp;·&nbsp;
  <a href="README_LINUX.md">Linux</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_dev">Telegram</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_support_bot">Поддержка</a>
  &nbsp;·&nbsp;
  <a href="README.en.md">English</a>
</p>

</div>

---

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

---

## Возможности

- **Единый интерфейс на всех устройствах** — пружинные анимации Material 3 Expressive, морфинг-кнопка подключения, живая волна трафика и мгновенный отклик.
- **Протоколы:** `VLESS` (`REALITY`, `TLS`, `WebSocket`, `gRPC`, `HTTPUpgrade`, `XHTTP` / `SplitHTTP`), `Hysteria 2` / `Hysteria`, `TUIC`, `Trojan`, `VMess`, `Shadowsocks`, `WireGuard` (ссылки и `.conf`), `SOCKS5`, `HTTP(S)`.
- **Подписки:** остаток и лимит трафика, дата окончания, описание и кнопки от провайдера, передача `HWID` (можно отключить), переименование подписок, фоновое автообновление.
- **Умный пинг и автовыбор:** реальный замер задержки (TCP и прокси URL-test), автофильтр LTE и специальных маршрутов, ручное исключение любого сервера.
- **Гибкая маршрутизация:** *Весь трафик*, *Обход РФ и LAN*, *Приложения* (раздельное туннелирование на Android и по `.exe` на Windows).
- **Автообновления:** легковесный манифест `update.json` с проверкой `SHA-256`, скачиванием внутри приложения и установкой в один клик.

## Платформы

| Платформа | Файл | Особенности |
| --- | --- | --- |
| **Android** (8.0+) | `Lumix-<версия>-release.apk` | `arm64-v8a` / `armeabi-v7a`, QR-сканер, плитка в шторке, раздельное туннелирование |
| **Android TV** (7.0+) | `LumixTV-<версия>-release.apk` | Облегчённая сборка `armeabi-v7a`, управление с пульта (D-pad), перенос подписки по QR |
| **Windows** (10/11 x64) | `Lumix-Windows-Setup.exe` | `sing-box` и `Xray (Beta)`, системный прокси и `Wintun` TUN, трей, `Ctrl+K` / `Ctrl+P` / `Ctrl+R` |
| **macOS** (12.0+) | `Lumix-macOS-x64.dmg` | Системный прокси и `utun` TUN, `lumix://`, QR-перенос, Apple Shortcuts, `⌘K` / `⌘P` / `⌘R` |
| **Linux** (Beta) | `Lumix-Linux-x64.tar.gz` | Arch / CachyOS · KDE Plasma, Wayland / XWayland, Monet из KDE, TUN (`/dev/net/tun`). [Инструкция](README_LINUX.md) |

## Кастомизация

В разделе **«Настройки → Темы и обои»**:

- **Material You Expressive и классический стиль** — системная, тёмная и светлая темы, отдельный переключатель **«Динамические цвета (Monet)»**.
- **Конструктор тем** — 2D HSV-палитра, быстрые пресеты, живой предпросмотр главного экрана, экспорт и импорт `.json`.
- **Обои внутри приложения** — глобально или для конкретной темы, с регулировкой затемнения.
- **Смена иконки на Android** — 4 встроенных тёмных значка и переключатель **Monet** для иконки.

## Благодарности

- **[SagerNet / nekohasekai](https://github.com/SagerNet/sing-box)** — ядро `sing-box`.
- **[Project X / XTLS](https://github.com/XTLS/Xray-core)** — движок `Xray-core` и протоколы `VLESS`, `REALITY`, `XHTTP`.
- **[Hiddify](https://github.com/hiddify)** — открытые наработки по интеграции `libbox` на Android.
- **[WireGuard Project](https://www.wintun.net/)** — драйвер виртуального интерфейса `Wintun` для Windows.

## Поддержать проект

- **DonationAlerts:** [donationalerts.com/r/querrka](https://www.donationalerts.com/r/querrka)
- Если проект оказался полезным, можно поставить ему звезду ⭐ на [GitHub](https://github.com/querr-dev/Lumix).

## Лицензия

Copyright © 2026 **[Querr](https://github.com/querr-dev)**. Распространяется под лицензией **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.
