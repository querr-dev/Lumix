#!/usr/bin/env bash
set -euo pipefail

# Self-check verification script for Lumix Desktop on Arch Linux / CachyOS (KDE Plasma Wayland/X11)
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PASS=0
WARN=0
FAIL=0

ok()   { echo "[PASS] $*"; PASS=$((PASS + 1)); }
warn() { echo "[WARN] $*"; WARN=$((WARN + 1)); }
fail() { echo "[FAIL] $*"; FAIL=$((FAIL + 1)); }

echo "========================================="
echo " Lumix Linux Self-Check (Arch / CachyOS) "
echo "========================================="

# 1. OS & Session info
echo "OS: $(uname -srm)"
echo "Desktop: ${XDG_CURRENT_DESKTOP:-unknown} | Session: ${XDG_SESSION_TYPE:-unknown}"

# 2. Required & optional system dependencies
if command -v java >/dev/null 2>&1; then
  JVER="$(java -version 2>&1 | head -n 1)"
  ok "Java found: $JVER"
else
  fail "Java 21 not found (install: sudo pacman -S jdk21-openjdk)"
fi

for bin in sing-box xray; do
  if command -v "$bin" >/dev/null 2>&1; then
    ok "Core binary in PATH: $(command -v "$bin")"
  elif [[ -x "$ROOT_DIR/desktop/resources/linux/$bin" ]]; then
    ok "Bundled core binary executable: $ROOT_DIR/desktop/resources/linux/$bin"
  elif [[ -x "$HOME/.local/share/lumix/bin/$bin" ]]; then
    ok "User core binary executable: $HOME/.local/share/lumix/bin/$bin"
  else
    if [[ "$bin" == "sing-box" ]]; then
      fail "sing-box not found (install: sudo pacman -S sing-box)"
    else
      warn "xray not found (optional Beta/XHTTP engine; install: sudo pacman -S xray)"
    fi
  fi
done

for tool in kdialog kwriteconfig6 qdbus6 pkexec xdg-open; do
  if command -v "$tool" >/dev/null 2>&1; then
    ok "KDE/Linux integration tool found: $tool"
  else
    warn "Optional tool missing: $tool"
  fi
done

# 3. TUN device & capability check
if [[ -c /dev/net/tun ]]; then
  ok "/dev/net/tun character device is available"
else
  warn "/dev/net/tun not present (load kernel module: sudo modprobe tun)"
fi

SB_BIN="$(command -v sing-box 2>/dev/null || echo "$ROOT_DIR/desktop/resources/linux/sing-box")"
if [[ -x "$SB_BIN" ]] && command -v getcap >/dev/null 2>&1; then
  if getcap "$SB_BIN" 2>/dev/null | grep -qi "cap_net_admin"; then
    ok "sing-box has cap_net_admin (passwordless TUN ready)"
  else
    warn "sing-box lacks cap_net_admin (TUN will prompt via pkexec; for passwordless TUN run: sudo setcap cap_net_admin,cap_net_bind_service=+ep $SB_BIN)"
  fi
fi

# 4. XDG config & data directories read/write check
CFG_DIR="${XDG_CONFIG_HOME:-$HOME/.config}/lumix"
DATA_DIR="${XDG_DATA_HOME:-$HOME/.local/share}/lumix"
mkdir -p "$CFG_DIR" "$DATA_DIR"
TEST_FILE="$CFG_DIR/.selfcheck_rw"
if echo "ok" > "$TEST_FILE" && [[ "$(cat "$TEST_FILE")" == "ok" ]]; then
  rm -f "$TEST_FILE"
  ok "XDG directories writable: $CFG_DIR & $DATA_DIR"
else
  fail "Cannot read/write XDG config directory: $CFG_DIR"
fi

# 5. Network reachability check (GitHub update manifest)
if command -v curl >/dev/null 2>&1; then
  HTTP_CODE="$(curl -s -o /dev/null -w '%{http_code}' --max-time 8 https://raw.githubusercontent.com/querr-dev/Lumix/main/update.json || echo 000)"
  if [[ "$HTTP_CODE" == "200" ]]; then
    ok "Network check: update.json reachable (HTTP 200)"
  else
    warn "Network check: update.json returned HTTP $HTTP_CODE"
  fi
fi

# 6. Gradle unit tests
echo "==> Running Gradle unit tests (:desktop:test)..."
if (cd "$ROOT_DIR" && chmod +x ./gradlew && ./gradlew :desktop:test --quiet); then
  ok "Gradle :desktop:test passed"
else
  fail "Gradle :desktop:test failed"
fi

# 7. GUI smoke test (if display is active and --gui flag passed)
if [[ "${1:-}" == "--gui" ]]; then
  BIN="$ROOT_DIR/desktop/build/compose/binaries/main/app/Lumix/bin/Lumix"
  if [[ ! -x "$BIN" ]]; then
    echo "==> Building distributable first..."
    (cd "$ROOT_DIR" && ./gradlew :desktop:createDistributable)
  fi
  echo "==> Smoke-testing GUI launch (5s)..."
  timeout 5s "$BIN" >"$DATA_DIR/smoke_wayland.log" 2>&1 || true
  if grep -Eqi "SIGSEGV|EXCEPTION_ACCESS_VIOLATION|UnsatisfiedLinkError" "$DATA_DIR/smoke_wayland.log"; then
    fail "GUI crash detected in $DATA_DIR/smoke_wayland.log"
  else
    ok "GUI launched cleanly without fatal errors (log: $DATA_DIR/smoke_wayland.log)"
  fi
  # Ensure zero lingering sing-box/xray processes spawned by Lumix
  if pgrep -f "$CFG_DIR/sing-box-config.json" >/dev/null 2>&1; then
    fail "Leftover sing-box process still running after exit!"
  else
    ok "No leftover background core processes"
  fi
fi

echo "========================================="
echo " Summary: PASS=$PASS | WARN=$WARN | FAIL=$FAIL"
echo "========================================="
[[ "$FAIL" -eq 0 ]]
