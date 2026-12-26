# Lumix

Free open-source VPN client in the Material 3 Expressive style for Android, Android TV, Windows, macOS, and Linux (Beta). Powered by `sing-box` and `Xray`.

<div align="center">

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-hero-en-dark.svg"><img src="docs/assets/lumix-hero-en-light.svg" width="100%" alt="Lumix — Next-gen VPN client"></picture>

<br />

<p>
<a href="https://github.com/querr-dev/Lumix/releases/download/v2.1.1/Lumix-2.1.1-release.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-android-dark.svg"><img src="docs/assets/lumix-plat-android-light.svg" width="19%" alt="Download Lumix for Android"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/download/v2.1.1/LumixTV-2.1.1-release.apk"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-tv-dark.svg"><img src="docs/assets/lumix-plat-tv-light.svg" width="19%" alt="Download Lumix for Android TV"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-Windows-Setup.exe"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-windows-dark.svg"><img src="docs/assets/lumix-plat-windows-light.svg" width="19%" alt="Download Lumix for Windows"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-macOS-x64.dmg"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-macos-dark.svg"><img src="docs/assets/lumix-plat-macos-light.svg" width="19%" alt="Download Lumix for macOS"></picture></a>
<a href="https://github.com/querr-dev/Lumix/releases/latest/download/Lumix-Linux-x64.tar.gz"><picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-plat-linux-dark.svg"><img src="docs/assets/lumix-plat-linux-light.svg" width="19%" alt="Download Lumix for Linux (Beta)"></picture></a>
</p>

<br />

<picture><source media="(prefers-color-scheme: dark)" srcset="docs/assets/lumix-features-en-dark.svg"><img src="docs/assets/lumix-features-en-light.svg" width="100%" alt="Lumix Key Features"></picture>

<p>
  <a href="https://querr-dev.github.io/Lumix/"><b>Website</b></a>
  &nbsp;·&nbsp;
  <a href="https://github.com/querr-dev/Lumix/releases/latest">Releases</a>
  &nbsp;·&nbsp;
  <a href="README_LINUX.md">Linux</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_dev">Telegram</a>
  &nbsp;·&nbsp;
  <a href="https://t.me/lumix_support_bot">Support</a>
  &nbsp;·&nbsp;
  <a href="README.md">Русский</a>
</p>

</div>

---

## About installation warnings

These are standard system notifications for apps distributed directly through GitHub (without a paid Apple Developer certificate and outside Google Play). Lumix is fully open source under **GPL-3.0**, and **SHA-256** checksums for every release file are published in [`update.json`](update.json) and on the release page.

- **macOS (Gatekeeper):** if macOS says *"Apple could not verify Lumix is free of malware"*:
  1. Click **Done**.
  2. Open **System Settings → Privacy & Security** and click **Open Anyway**.
  3. Or run in Terminal:
     ```bash
     sudo xattr -rd com.apple.quarantine /Applications/Lumix.app
     ```
- **Android (Google Play Protect):** if a warning appears while installing the APK, tap **More details → Install anyway**.

---

## Features

- **Unified interface across all devices** — spring animations in Material 3 Expressive, morphing connect button, live traffic wave, and instant responsiveness.
- **Protocols:** `VLESS` (`REALITY`, `TLS`, `WebSocket`, `gRPC`, `HTTPUpgrade`, `XHTTP` / `SplitHTTP`), `Hysteria 2` / `Hysteria`, `TUIC`, `Trojan`, `VMess`, `Shadowsocks`, `WireGuard` (URIs and `.conf`), `SOCKS5`, `HTTP(S)`.
- **Subscriptions:** remaining/total traffic, expiration date, provider announcements and quick buttons, `HWID` header support (toggleable), subscription renaming, background auto-refresh.
- **Smart ping & auto-select:** real latency checks (TCP and proxy URL-test), automatic filtering for LTE/special routes, manual server exclusion.
- **Flexible routing:** *All traffic*, *Bypass RU & LAN*, *Per-app* (split tunneling on Android and by `.exe` on Windows).
- **Auto-updates:** lightweight `update.json` manifest with `SHA-256` verification, in-app download, and one-click install.

## Platforms

| Platform | File | Highlights |
| --- | --- | --- |
| **Android** (8.0+) | `Lumix-<version>-release.apk` | `arm64-v8a` / `armeabi-v7a`, QR scanner, Quick Settings tile, per-app split tunneling |
| **Android TV** (7.0+) | `LumixTV-<version>-release.apk` | Lightweight `armeabi-v7a` build, D-pad remote control, QR subscription transfer |
| **Windows** (10/11 x64) | `Lumix-Windows-Setup.exe` | `sing-box` & `Xray (Beta)`, system proxy and `Wintun` TUN, tray menu, `Ctrl+K` / `Ctrl+P` / `Ctrl+R` |
| **macOS** (12.0+) | `Lumix-macOS-x64.dmg` | System proxy and `utun` TUN, `lumix://`, QR transfer, Apple Shortcuts, `⌘K` / `⌘P` / `⌘R` |
| **Linux** (Beta) | `Lumix-Linux-x64.tar.gz` | Arch / CachyOS · KDE Plasma, Wayland / XWayland, KDE Monet accent, TUN (`/dev/net/tun`). [Guide](README_LINUX.md) |

## Customization

Under **Settings → Themes & Wallpaper**:

- **Material You Expressive & Classic styles** — system, dark, and light themes, with a separate **Dynamic colors (Monet)** toggle.
- **Theme builder** — 2D HSV palette, quick presets, live home screen preview, `.json` export/import.
- **In-app wallpaper** — global or per-theme, with adjustable dimming.
- **App icon switcher on Android** — 4 built-in dark icons with an optional **Monet** toggle for the icon.

## Credits

- **[SagerNet / nekohasekai](https://github.com/SagerNet/sing-box)** — `sing-box` core.
- **[Project X / XTLS](https://github.com/XTLS/Xray-core)** — `Xray-core` engine and `VLESS`, `REALITY`, `XHTTP`.
- **[Hiddify](https://github.com/hiddify)** — open-source `libbox` integration work on Android.
- **[WireGuard Project](https://www.wintun.net/)** — `Wintun` virtual network adapter driver for Windows.

## Support the project

- **DonationAlerts:** [donationalerts.com/r/querrka](https://www.donationalerts.com/r/querrka)
- If you find Lumix useful, feel free to leave a ⭐ star on [GitHub](https://github.com/querr-dev/Lumix).

## License

Copyright © 2026 **[Querr](https://github.com/querr-dev)**. Licensed under the **[GNU General Public License v3.0 (GPL-3.0)](LICENSE)**.
