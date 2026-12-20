#!/usr/bin/env bash
set -euo pipefail

# Build script for Lumix Desktop on macOS (Intel x64 & Apple Silicon arm64)
# Produces:
#   1) Native app bundle:  desktop/build/compose/binaries/main/app/Lumix.app
#   2) Distributable DMG:  Lumix-macOS-<arch>.dmg

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"

ARCH_RAW="$(uname -m)"
if [[ "$ARCH_RAW" == "arm64" ]]; then
  ARCH_LABEL="arm64"
else
  ARCH_LABEL="x64"
fi

MACOS_RES_DIR="$ROOT_DIR/desktop/resources/macos"
mkdir -p "$MACOS_RES_DIR"

echo "==> [1/5] Checking Java 21 toolchain..."
if [[ -z "${JAVA_HOME:-}" ]]; then
  if /usr/libexec/java_home -v 21 >/dev/null 2>&1; then
    export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
  elif [[ -d "$HOME/.jdks/temurin-21/Contents/Home" ]]; then
    export JAVA_HOME="$HOME/.jdks/temurin-21/Contents/Home"
  fi
fi

if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
  export PATH="$JAVA_HOME/bin:$PATH"
fi

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java 21 not found. Install Temurin JDK 21 (e.g. brew install --cask temurin@21)." >&2
  exit 1
fi
java -version

echo "==> [2/5] Preparing macOS core binaries (sing-box & xray) in $MACOS_RES_DIR..."
for bin in sing-box xray; do
  target="$MACOS_RES_DIR/$bin"
  if [[ -f "$target" ]]; then
    chmod +x "$target"
    echo "    Found bundled $bin -> $target"
  elif command -v "$bin" >/dev/null 2>&1; then
    sys_bin="$(command -v "$bin")"
    cp -f "$sys_bin" "$target"
    chmod +x "$target"
    echo "    Copied system $bin ($sys_bin) -> $target"
  else
    echo "    WARN: '$bin' not found in PATH or $MACOS_RES_DIR (app will fall back to system PATH at runtime)."
  fi
done

for geo in geoip.dat geosite.dat; do
  if [[ ! -f "$MACOS_RES_DIR/$geo" && -f "$ROOT_DIR/desktop/resources/windows/$geo" ]]; then
    cp -f "$ROOT_DIR/desktop/resources/windows/$geo" "$MACOS_RES_DIR/$geo"
  fi
done

echo "==> [3/5] Running unit tests..."
chmod +x "$ROOT_DIR/gradlew"
./gradlew :desktop:test

echo "==> [4/5] Building native Lumix.app bundle..."
./gradlew :desktop:createDistributable

APP_BUNDLE="$ROOT_DIR/desktop/build/compose/binaries/main/app/Lumix.app"
if [[ ! -d "$APP_BUNDLE" ]]; then
  echo "ERROR: Expected app bundle not found at $APP_BUNDLE" >&2
  exit 1
fi

# Ensure bundled binaries inside Lumix.app remain executable
for bin in sing-box xray; do
  if [[ -f "$APP_BUNDLE/Contents/app/resources/$bin" ]]; then
    chmod +x "$APP_BUNDLE/Contents/app/resources/$bin"
  fi
done

# Ad-hoc sign with network client/server entitlements so macOS Local Network / Bonjour works reliably
if [[ -f "$ROOT_DIR/desktop/macos-entitlements.plist" ]]; then
  echo "    Signing Lumix.app with Local Network entitlements..."
  codesign --force --deep --sign - --entitlements "$ROOT_DIR/desktop/macos-entitlements.plist" "$APP_BUNDLE" || true
fi

echo "==> [5/5] Building styled distributable DMG..."
BG_TIFF="$ROOT_DIR/packaging/macos/dmg-background.tiff"
if [[ ! -f "$BG_TIFF" ]]; then
  echo "    Generating Retina DMG background..."
  swift "$ROOT_DIR/packaging/macos/generate-dmg-bg.swift" "$ROOT_DIR/packaging/macos"
  tiffutil -cathidpicheck \
    "$ROOT_DIR/packaging/macos/dmg-background-1x.png" \
    "$ROOT_DIR/packaging/macos/dmg-background-2x.png" \
    -out "$BG_TIFF"
  rm -f "$ROOT_DIR/packaging/macos/dmg-background-1x.png"
fi

STAGE_DIR="$ROOT_DIR/desktop/build/macos-dmg-stage"
RW_DMG="$ROOT_DIR/desktop/build/Lumix-temp-rw.dmg"
DMG_OUT="$ROOT_DIR/Lumix-macOS-${ARCH_LABEL}.dmg"
VOL_NAME="Lumix"

rm -rf "$STAGE_DIR" "$RW_DMG" "$DMG_OUT"
mkdir -p "$STAGE_DIR/.background"
cp -a "$APP_BUNDLE" "$STAGE_DIR/"
ln -s /Applications "$STAGE_DIR/Applications"
cp -f "$BG_TIFF" "$STAGE_DIR/.background/background.tiff"

if [[ -f "$ROOT_DIR/desktop/src/main/resources/lumix.icns" ]]; then
  cp -f "$ROOT_DIR/desktop/src/main/resources/lumix.icns" "$STAGE_DIR/.VolumeIcon.icns"
fi

# Detach any previously mounted Lumix volume
if [[ -d "/Volumes/$VOL_NAME" ]]; then
  hdiutil detach "/Volumes/$VOL_NAME" -force >/dev/null 2>&1 || true
fi

# Create read-write DMG to configure Finder window & icon positions
hdiutil create -volname "$VOL_NAME" -srcfolder "$STAGE_DIR" -ov -format UDRW "$RW_DMG"
MOUNT_DIR="$(hdiutil attach -readwrite -noverify -noautoopen "$RW_DMG" | awk -F'\t' '/\/Volumes\// {print $NF; exit}')"
echo "    Mounted RW image at: $MOUNT_DIR"

if command -v SetFile >/dev/null 2>&1 && [[ -f "$MOUNT_DIR/.VolumeIcon.icns" ]]; then
  SetFile -c icnC "$MOUNT_DIR/.VolumeIcon.icns" || true
  SetFile -a C "$MOUNT_DIR" || true
fi

# Configure Finder icon view, banner background, window size (640x400), and icon positions
osascript <<EOF
tell application "Finder"
  tell disk "$VOL_NAME"
    open
    delay 1
    set current view of container window to icon view
    set toolbar visible of container window to false
    set statusbar visible of container window to false
    set the bounds of container window to {260, 180, 900, 580}
    set viewOptions to the icon view options of container window
    set arrangement of viewOptions to not arranged
    set icon size of viewOptions to 112
    set text size of viewOptions to 13
    set background color of viewOptions to {63736, 63222, 65021}
    set background picture of viewOptions to file ".background:background.tiff"
    set position of item "Lumix.app" of container window to {175, 225}
    set position of item "Applications" of container window to {465, 225}
    close
    open
    update without registering applications
    delay 2
    close
  end tell
end tell
EOF

sync
hdiutil detach "$MOUNT_DIR" -quiet || hdiutil detach "$MOUNT_DIR" -force
hdiutil convert "$RW_DMG" -format UDZO -imagekey zlib-level=9 -ov -o "$DMG_OUT"
rm -f "$RW_DMG"
echo "    Created styled DMG: $DMG_OUT"

echo "==> DONE! App: $APP_BUNDLE | DMG: $DMG_OUT"
