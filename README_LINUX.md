# Lumix для Linux (Arch Linux / CachyOS · KDE Plasma)

Нативная сборка **Lumix Desktop** для Linux с полностью сохранённым интерфейсом **Material 3 Expressive** (Compose Multiplatform / Skia), поддержкой **KDE Plasma (Wayland и X11/XWayland)**, системного акцента **Monet** из `kdeglobals`, нативных диалогов **kdialog**, системного прокси KDE (`kioslaverc`) и **TUN-режима** через `/dev/net/tun`.

---

## 1. Установка системных пакетов (Arch Linux / CachyOS)

```bash
sudo pacman -S --needed \
  jdk21-openjdk \
  sing-box \
  xray \
  kdialog \
  polkit \
  xdg-utils \
  libcap
```

Опционально для сборки универсального `.AppImage`:
```bash
paru -S appimagetool-bin
# или: yay -S appimagetool-bin
```

### Беспарольный режим TUN (рекомендуется)
Чтобы включать **TUN-интерфейс (`/dev/net/tun`)** без запроса пароля `pkexec` при каждом подключении, один раз выдайте capability `cap_net_admin` бинарнику `sing-box`:
```bash
sudo setcap cap_net_admin,cap_net_bind_service=+ep "$(command -v sing-box)"
```
*(Если этого не делать, Lumix в режиме TUN автоматически запросит права через нативное окно Polkit / `pkexec` в KDE Plasma, а режим «Системный прокси» работает без прав root вообще.)*

---

## 2. Хранение данных (XDG Base Directory)
- **Конфиги и состояние:** `~/.config/lumix/` (`state.json`, `sing-box-config.json`, `xray-config.json`)
- **Данные, логи, обои и обновления:** `~/.local/share/lumix/` (`core.log`, `wallpapers/`, `updates/`, `bin/`, `lumix-instance.lock`)

---

## 3. Запуск в режиме разработки (Dev)

```bash
chmod +x ./gradlew
./gradlew :desktop:run
```

Если в вашей сессии Wayland требуется принудительный запуск через XWayland:
```bash
GDK_BACKEND=x11 _JAVA_AWT_WM_NONREPARENTING=1 ./gradlew :desktop:run
```

---

## 4. Сборка готового релиза (бинарник, `.tar.gz` и `.AppImage`)

```bash
chmod +x packaging/linux/build-linux.sh
./packaging/linux/build-linux.sh
```

Скрипт соберёт:
1. Автономный запускаемый бинарник: `desktop/build/compose/binaries/main/app/Lumix/bin/Lumix`
2. Портативный архив для Arch/CachyOS: `Lumix-Linux-x64.tar.gz` *(внутри есть `./install-user.sh` для установки в `~/.local/opt/lumix`, `~/.local/bin/lumix` и меню приложений KDE)*
3. Универсальный `Lumix-x86_64.AppImage` *(если установлен `appimagetool`)*

---

## 5. Проверка работоспособности (Self-Check)

```bash
chmod +x verify_linux.sh
./verify_linux.sh          # проверка пакетов, XDG-путей, прав, сети и JUnit-тестов
./verify_linux.sh --gui    # дополнительно: дымовой тест запуска GUI и чистого выхода
```
