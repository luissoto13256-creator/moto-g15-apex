#!/usr/bin/env bash
# Suite de pruebas automatizadas para G15 Apex (sintaxis shell, dry-run, mock-device, APK y Magisk ZIP)
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PASS=0
FAIL=0

check() {
    local name="$1"
    shift
    if "$@"; then
        echo "[PASS] $name"
        PASS=$((PASS + 1))
    else
        echo "[FAIL] $name" >&2
        FAIL=$((FAIL + 1))
    fi
}

echo "=== G15 Apex Verification Suite ==="

# 1. Shell syntax checks
check "POSIX sh -n scripts/g15_apex.sh" sh -n "$ROOT/scripts/g15_apex.sh"
check "bash -n scripts/run_from_pc.sh" bash -n "$ROOT/scripts/run_from_pc.sh"
check "bash -n app/build.sh" bash -n "$ROOT/app/build.sh"
for f in "$ROOT"/magisk-module/*.sh "$ROOT/magisk-module/META-INF/com/google/android/update-binary"; do
    check "sh -n $(basename "$f")" sh -n "$f"
done

# 2. Functional dry-run tests for g15_apex.sh
check "g15_apex.sh --help" bash -c "sh '$ROOT/scripts/g15_apex.sh' --help | grep -q 'Moto G15'"
check "g15_apex.sh --dry-run gaming contains game_overlay" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming --factor 0.75 | grep -q 'device_config put game_overlay'"
check "g15_apex.sh --dry-run gaming contains cached_apps_freezer" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming | grep -q 'cached_apps_freezer enabled'"
check "g15_apex.sh --dry-run gaming excludes fixed-perf by default" bash -c "! sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming | grep -q 'set-fixed-performance-mode-enabled true'"
check "g15_apex.sh --dry-run gaming + --fixed-clock enables it" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming --fixed-clock | grep -q 'set-fixed-performance-mode-enabled true'"
check "g15_apex.sh --dry-run editing disables downscale" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile editing | grep -q 'device_config delete game_overlay'"
check "g15_apex.sh --dry-run debloat uses reversible disable-user" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --debloat-apply | grep -q 'pm disable-user --user 0'"
check "g15_apex.sh --dry-run downscale validates pkg" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --downscale 0.80 --pkg com.dts.freefiremax | grep -q 'downscaleFactor=0.80'"
check "g15_apex.sh --dry-run root-tune gaming" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --root-tune gaming | grep -q 'swappiness'"
check "g15_apex.sh rejects unknown option" bash -c "! sh '$ROOT/scripts/g15_apex.sh' --invalid-flag >/dev/null 2>&1"

# 3. Ensure no fake placebo tweaks slipped into g15_apex.sh
check "No 120Hz/90Hz placebo in script" bash -c "! grep -qiE 'peak_refresh_rate.*120|min_refresh_rate.*120|debug.sf.hw=1|ro.HOME_APP_ADJ' '$ROOT/scripts/g15_apex.sh'"

# 4. APK checks (if built)
APK="$ROOT/app/build/G15Apex-v1.0.0.apk"
if [ -f "$APK" ]; then
    BT="${ANDROID_HOME:-/opt/android-sdk}/build-tools/35.0.0"
    check "APK signature verified" "$BT/apksigner" verify "$APK"
    check "APK has NO INTERNET permission" bash -c "! '$BT/aapt2' dump permissions '$APK' | grep -q 'android.permission.INTERNET'"
    check "APK declares Shizuku API_V23 permission" bash -c "'$BT/aapt2' dump permissions '$APK' | grep -q 'moe.shizuku.manager.permission.API_V23'"
    check "APK targets Android 15 (targetSdk 35)" bash -c "'$BT/aapt2' dump badging '$APK' | grep -q \"targetSdkVersion:'35'\""
    check "APK contains classes.dex" bash -c "unzip -l '$APK' | grep -q 'classes.dex'"
fi

# 5. Magisk ZIP checks (if built)
MZIP="$ROOT/dist/G15-Apex-Magisk-v1.0.0.zip"
if [ -f "$MZIP" ]; then
    check "Magisk ZIP contains module.prop" bash -c "unzip -l '$MZIP' | grep -q 'module.prop'"
    check "Magisk ZIP contains customize.sh" bash -c "unzip -l '$MZIP' | grep -q 'customize.sh'"
    check "Magisk ZIP contains service.sh" bash -c "unzip -l '$MZIP' | grep -q 'service.sh'"
    check "Magisk ZIP contains action.sh" bash -c "unzip -l '$MZIP' | grep -q 'action.sh'"
    check "Magisk ZIP contains META-INF update-binary" bash -c "unzip -l '$MZIP' | grep -q 'META-INF/com/google/android/update-binary'"
fi

echo "=== Resultado: PASS=$PASS FAIL=$FAIL ==="
[ "$FAIL" -eq 0 ]
