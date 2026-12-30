#!/usr/bin/env bash
# G15 Apex — Launcher desde PC (Linux/macOS) vía ADB
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
LOCAL_SH="${SCRIPT_DIR}/g15_apex.sh"
REMOTE_SH="/data/local/tmp/g15_apex.sh"

if ! command -v adb >/dev/null 2>&1; then
    echo "[ERROR] adb no está en PATH. Instala Android Platform Tools." >&2
    exit 1
fi

echo "[g15-apex] Esperando dispositivo ADB..."
adb wait-for-device

DEVICE="$(adb shell getprop ro.product.device | tr -d '\r')"
MODEL="$(adb shell getprop ro.product.model | tr -d '\r')"
echo "[g15-apex] Conectado: ${MODEL} (${DEVICE})"
if [ "$DEVICE" != "lamu" ] && [ "$DEVICE" != "lamul" ] && [ "$DEVICE" != "lamulg" ]; then
    echo "[WARN] Este dispositivo no reporta codename lamu (Moto G15). Continúa bajo tu responsabilidad."
fi

adb push "$LOCAL_SH" "$REMOTE_SH" >/dev/null
adb shell chmod 755 "$REMOTE_SH"

if [ "$#" -eq 0 ]; then
    adb shell sh "$REMOTE_SH" --diag
else
    adb shell sh "$REMOTE_SH" "$@"
fi
