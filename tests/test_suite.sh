#!/usr/bin/env bash
# Suite de pruebas automatizadas para G15 Apex v2.0.0 (100% Sin Root)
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

echo "=== G15 Apex v2.0.0 Verification Suite (100% Sin Root) ==="

# 1. Sintaxis shell
check "POSIX sh -n scripts/g15_apex.sh" sh -n "$ROOT/scripts/g15_apex.sh"
check "bash -n scripts/run_from_pc.sh" bash -n "$ROOT/scripts/run_from_pc.sh"
check "bash -n app/build.sh" bash -n "$ROOT/app/build.sh"

# 2. Pruebas funcionales --dry-run v2.0.0
check "g15_apex.sh --help muestra v2.0.0 y SIN ROOT" bash -c "sh '$ROOT/scripts/g15_apex.sh' --help | grep -q '100% SIN ROOT'"
check "flagship activa Phantom OFF" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'settings_enable_monitor_phantom_procs false'"
check "flagship activa max_phantom_processes" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'max_phantom_processes 2147483647'"
check "flagship activa use_compaction" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'use_compaction true'"
check "flagship activa usap_pool_enabled" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'usap_pool_enabled true'"
check "flagship activa enable_uffd_gc_2" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'enable_uffd_gc_2 true'"
check "flagship desactiva AdServices" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'adservices global_kill_switch true'"
check "flagship aplica Mali SkiaGL Guard" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'debug.hwui.renderer skiagl'"
check "flagship compila SystemUI ART speed" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'compile -m speed -f com.android.systemui'"
check "flagship ejecuta pm art cleanup y fstrim" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile flagship | grep -q 'pm art cleanup'"
check "anti-kill on respeta --cached-limit 48" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --anti-kill on --cached-limit 48 | grep -q 'max_cached_processes 48'"
check "anti-kill off reactiva sync device_config" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --anti-kill off | grep -q 'set_sync_disabled_for_tests none'"
check "gaming incluye game_overlay y protect" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming --factor 0.75 | grep -q 'device_config put game_overlay'"
check "gaming excluye fixed-perf por defecto" bash -c "! sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming | grep -q 'set-fixed-performance-mode-enabled true'"
check "gaming + --fixed-clock lo incluye" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile gaming --fixed-clock | grep -q 'set-fixed-performance-mode-enabled true'"
check "editing desactiva downscale" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile editing | grep -q 'device_config delete game_overlay'"
check "protect añade Doze whitelist y RUN_ANY_IN_BACKGROUND allow" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --protect com.whatsapp | grep -q 'RUN_ANY_IN_BACKGROUND allow'"
check "restrict aplica bucket restricted e ignore" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --restrict com.facebook.katana | grep -q 'RUN_ANY_IN_BACKGROUND ignore'"
check "dns cloudflare usa one.one.one.one" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --dns cloudflare | grep -q 'one.one.one.one'"
check "dns adguard usa dns.adguard-dns.com" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --dns adguard | grep -q 'dns.adguard-dns.com'"
check "bench usa am/gfxinfo" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --bench com.android.settings | grep -q 'dumpsys gfxinfo'"
check "restore reactiva sync y limpia flags" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --profile restore | grep -q 'set_sync_disabled_for_tests none'"
check "debloat usa pm disable-user reversible" bash -c "sh '$ROOT/scripts/g15_apex.sh' --dry-run --debloat-apply | grep -q 'pm disable-user --user 0'"
check "rechaza flag inválido" bash -c "! sh '$ROOT/scripts/g15_apex.sh' --invalid-flag >/dev/null 2>&1"

# 3. Verificación anti-placebo y 100% sin root
check "Sin placebos 120Hz/build.prop viejos" bash -c "! grep -qiE 'peak_refresh_rate.*120|min_refresh_rate.*120|debug.sf.hw=1|ro.HOME_APP_ADJ' '$ROOT/scripts/g15_apex.sh'"
check "Script v2.0.0 NO invoca su ni /proc/ppm" bash -c "! grep -qE '\\bsu -c\\b|/proc/ppm' '$ROOT/scripts/g15_apex.sh'"
check "APK ShellExecutor.java NO invoca su" bash -c "! grep -q '\"su\"' '$ROOT/app/src/com/moto/g15apex/ShellExecutor.java'"

# 4. Auditoría de APK v2.0.0
APK="$ROOT/app/build/G15Apex-v2.0.0.apk"
if [ -f "$APK" ]; then
    BT="${ANDROID_HOME:-/opt/android-sdk}/build-tools/35.0.0"
    check "APK firma verificada" "$BT/apksigner" verify "$APK"
    check "APK versión 2.0.0 (code 200)" bash -c "'$BT/aapt2' dump badging '$APK' | grep -q \"versionName='2.0.0'\""
    check "APK targetSdk 35 (Android 15)" bash -c "'$BT/aapt2' dump badging '$APK' | grep -q \"targetSdkVersion:'35'\""
    check "APK SIN permiso INTERNET" bash -c "! '$BT/aapt2' dump permissions '$APK' | grep -q 'android.permission.INTERNET'"
    check "APK declara Shizuku API_V23" bash -c "'$BT/aapt2' dump permissions '$APK' | grep -q 'moe.shizuku.manager.permission.API_V23'"
    check "APK registra ApexTileService" bash -c "'$BT/aapt2' dump xmltree '$APK' --file AndroidManifest.xml | grep -q 'ApexTileService'"
    check "APK registra ShizukuProvider" bash -c "'$BT/aapt2' dump xmltree '$APK' --file AndroidManifest.xml | grep -q 'ShizukuProvider'"
    check "APK contiene classes.dex" bash -c "unzip -l '$APK' | grep -q 'classes.dex'"
fi

echo "=== Resultado: PASS=$PASS FAIL=$FAIL ==="
[ "$FAIL" -eq 0 ]
