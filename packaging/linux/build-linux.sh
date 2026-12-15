#!/usr/bin/env bash
set -euo pipefail

# Build script for Lumix Desktop on Arch Linux / CachyOS (x86_64)
# Produces:
#   1) Standalone executable bundle: desktop/build/compose/binaries/main/app/Lumix/bin/Lumix
#   2) Portable archive:             Lumix-Linux-x64.tar.gz
#   3) AppImage (if appimagetool or Gradle packageAppImage succeeds): Lumix-x86_64.AppImage

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

LINUX_RES_DIR="$ROOT_DIR/desktop/resources/linux"
mkdir -p "$LINUX_RES_DIR"

echo "==> [1/5] Checking Java 21 toolchain..."
if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: java not found. Install JDK 21: sudo pacman -S jdk21-openjdk" >&2
  exit 1
fi
java -version

echo "==> [2/5] Preparing Linux core binaries (sing-box & xray) in $LINUX_RES_DIR..."
copy_or_warn() {
  local name="$1"
  local target="$LINUX_RES_DIR/$name"
  if [[ -f "$target" ]]; then
    chmod +x "$target"
    echo "    Found bundled $name -> $target"
    return 0
  fi
  if command -v "$name" >/dev/null 2>&1; then
    local sys_bin
    sys_bin="$(command -v "$name")"
    cp -f "$sys_bin" "$target"
    chmod +x "$target"
    echo "    Copied system $name ($sys_bin) -> $target"
    return 0
  fi
  echo "    WARN: '$name' not found in PATH or $LINUX_RES_DIR (app will still fall back to system PATH at runtime)."
}

copy_or_warn "sing-box"
copy_or_warn "xray"

# Reuse shared geoip.dat / geosite.dat if present
for geo in geoip.dat geosite.dat; do
  if [[ ! -f "$LINUX_RES_DIR/$geo" && -f "$ROOT_DIR/desktop/resources/windows/$geo" ]]; then
    cp -f "$ROOT_DIR/desktop/resources/windows/$geo" "$LINUX_RES_DIR/$geo"
  fi
done

echo "==> [3/5] Running unit tests & building Linux distributable..."
chmod +x "$ROOT_DIR/gradlew"
./gradlew :desktop:test :desktop:createDistributable

APP_BUNDLE_DIR="$ROOT_DIR/desktop/build/compose/binaries/main/app/Lumix"
if [[ ! -x "$APP_BUNDLE_DIR/bin/Lumix" ]]; then
  echo "ERROR: Expected executable not found at $APP_BUNDLE_DIR/bin/Lumix" >&2
  exit 1
fi

echo "==> [4/5] Packaging portable archive Lumix-Linux-x64.tar.gz..."
STAGE_DIR="$ROOT_DIR/desktop/build/linux-stage"
rm -rf "$STAGE_DIR"
mkdir -p "$STAGE_DIR/Lumix"
cp -a "$APP_BUNDLE_DIR/." "$STAGE_DIR/Lumix/"
cp -f "$ROOT_DIR/desktop/src/main/resources/lumix.png" "$STAGE_DIR/Lumix/lumix.png"
cp -f "$ROOT_DIR/packaging/linux/lumix.desktop" "$STAGE_DIR/Lumix/lumix.desktop"

cat > "$STAGE_DIR/Lumix/install-user.sh" <<'EOF'
#!/usr/bin/env bash
set -euo pipefail
SRC="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEST="$HOME/.local/opt/lumix"
mkdir -p "$DEST" "$HOME/.local/bin" "$HOME/.local/share/applications" "$HOME/.local/share/icons/hicolor/512x512/apps"
rm -rf "$DEST"
cp -a "$SRC" "$DEST"
chmod +x "$DEST/bin/Lumix"
ln -sf "$DEST/bin/Lumix" "$HOME/.local/bin/lumix"
cp -f "$DEST/lumix.png" "$HOME/.local/share/icons/hicolor/512x512/apps/lumix.png"
sed "s|^Exec=.*|Exec=$DEST/bin/Lumix %U|" "$DEST/lumix.desktop" > "$HOME/.local/share/applications/lumix.desktop"
update-desktop-database "$HOME/.local/share/applications" 2>/dev/null || true
echo "Lumix installed to $DEST (run 'lumix' or open from KDE Application Launcher)."
EOF
chmod +x "$STAGE_DIR/Lumix/install-user.sh"

tar -C "$STAGE_DIR" -czf "$ROOT_DIR/Lumix-Linux-x64.tar.gz" Lumix
echo "    Created: $ROOT_DIR/Lumix-Linux-x64.tar.gz"

echo "==> [5/5] Building AppImage (if appimagetool is available)..."
if command -v appimagetool >/dev/null 2>&1; then
  APPDIR="$ROOT_DIR/desktop/build/Lumix.AppDir"
  rm -rf "$APPDIR"
  mkdir -p "$APPDIR/usr/bin" "$APPDIR/usr/share/icons/hicolor/512x512/apps"
  cp -a "$APP_BUNDLE_DIR/." "$APPDIR/usr/"
  cp -f "$ROOT_DIR/desktop/src/main/resources/lumix.png" "$APPDIR/lumix.png"
  cp -f "$ROOT_DIR/desktop/src/main/resources/lumix.png" "$APPDIR/usr/share/icons/hicolor/512x512/apps/lumix.png"
  cp -f "$ROOT_DIR/packaging/linux/lumix.desktop" "$APPDIR/lumix.desktop"
  cat > "$APPDIR/AppRun" <<'EOF'
#!/usr/bin/env bash
HERE="$(dirname "$(readlink -f "${0}")")"
export _JAVA_AWT_WM_NONREPARENTING=1
exec "$HERE/usr/bin/Lumix" "$@"
EOF
  chmod +x "$APPDIR/AppRun"
  ARCH=x86_64 appimagetool "$APPDIR" "$ROOT_DIR/Lumix-x86_64.AppImage"
  chmod +x "$ROOT_DIR/Lumix-x86_64.AppImage"
  echo "    Created: $ROOT_DIR/Lumix-x86_64.AppImage"
else
  echo "    appimagetool not installed — skipping AppImage (install via 'paru -S appimagetool-bin' or use Lumix-Linux-x64.tar.gz)."
fi

echo "==> DONE!"
