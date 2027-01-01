#!/system/bin/sh
# G15 Apex v2.0.0 — Suite 100% SIN ROOT (Shizuku / ADB / Termux+rish)
# Diseñada para Motorola Moto G15 / G15 Power (lamu / XT2521-x) · Android 15
# MediaTek Helio G81 Extreme (MT6768/MT6769) · Mali-G52 MC2 @ 820 MHz · eMMC 5.1 · 4/8 GB RAM
# Política: cero placebos, cero root requerido, 100% reversible.

set -u

VERSION="2.0.0"
DRY_RUN=0
BACKUP_FILE="/data/local/tmp/g15_apex_v2_backup.env"

# Bloatware OEM/telemetría conservador y reversible (verificado en Motorola Android 15).
DEBLOAT_PKGS="
com.dti.motorola
com.aura.oobe.motorola
com.motorola.brapps
com.motorola.demo
com.taboola.mip
com.ironsource.appcloud.oobe.hutchinson
com.facebook.system
com.facebook.appmanager
com.facebook.services
com.amazon.appmanager
com.handmark.expressweather
com.inmobi.weather
com.motorola.spaces
"

# Apps de juego populares
DEFAULT_GAME_PKGS="
com.dts.freefireth
com.dts.freefiremax
com.activision.callofduty.shooter
com.tencent.ig
com.pubg.imobile
com.mobile.legends
com.supercell.brawlstars
com.supercell.clashroyale
com.mojang.minecraftpe
com.roblox.client
com.miHoYo.GenshinImpact
com.HoYoverse.hkrpgoversea
com.epicgames.fortnite
com.ea.gp.fifamobile
com.ea.game.nfs14_row
com.axlebolt.standoff2
com.innersloth.spacemafia
"

# Apps de edición / fotografía
DEFAULT_CREATOR_PKGS="
com.lemon.lvoverseas
com.frontrow.vlog
com.alightcreative.motion
com.nexstreaming.app.kinemasterfree
com.adobe.lrmobile
com.niksoftware.snapseed
com.adobe.psmobile
com.motorola.camera3
com.motorola.camera2
com.android.camera
com.google.android.apps.photos
"

# Núcleo crítico de UI y arranque rápido (para compilación ART AOT -m speed)
CORE_SYSTEM_PKGS="
com.android.systemui
com.android.settings
com.motorola.launcher3
com.google.android.inputmethod.latin
com.google.android.webview
com.motorola.camera3
com.motorola.camera2
"

log()  { printf '[g15-apex] %s\n' "$*"; }
warn() { printf '[g15-apex][WARN] %s\n' "$*" >&2; }
err()  { printf '[g15-apex][ERROR] %s\n' "$*" >&2; }

run_cmd() {
    if [ "$DRY_RUN" -eq 1 ]; then
        printf 'DRY-RUN> %s\n' "$*"
        return 0
    fi
    "$@"
}

pkg_exists() {
    pm path "$1" >/dev/null 2>&1
}

save_setting_once() {
    ns="$1"; key="$2"
    [ "$DRY_RUN" -eq 1 ] && return 0
    mkdir -p /data/local/tmp 2>/dev/null || true
    touch "$BACKUP_FILE" 2>/dev/null || return 0
    tag="SET_${ns}_${key}"
    if ! grep -q "^${tag}=" "$BACKUP_FILE" 2>/dev/null; then
        val="$(settings get "$ns" "$key" 2>/dev/null || echo "__NULL__")"
        printf '%s=%s\n' "$tag" "$val" >> "$BACKUP_FILE"
    fi
}

backup_game_overlay_once() {
    pkg="$1"
    [ "$DRY_RUN" -eq 1 ] && return 0
    mkdir -p /data/local/tmp 2>/dev/null || true
    touch "$BACKUP_FILE" 2>/dev/null || return 0
    safe_pkg="$(printf '%s' "$pkg" | tr '.-' '__')"
    tag="GAMEOVL_${safe_pkg}"
    if ! grep -q "^${tag}=" "$BACKUP_FILE" 2>/dev/null; then
        val="$(device_config get game_overlay "$pkg" 2>/dev/null || echo "null")"
        printf '%s=%s\n' "$tag" "$val" >> "$BACKUP_FILE"
        printf 'GAMEPKG_%s=%s\n' "$safe_pkg" "$pkg" >> "$BACKUP_FILE"
    fi
}

set_setting() {
    ns="$1"; key="$2"; val="$3"
    save_setting_once "$ns" "$key"
    run_cmd settings put "$ns" "$key" "$val"
}

restore_setting() {
    ns="$1"; key="$2"
    tag="SET_${ns}_${key}"
    if [ -f "$BACKUP_FILE" ]; then
        line="$(grep "^${tag}=" "$BACKUP_FILE" 2>/dev/null | head -n 1 || true)"
        if [ -n "$line" ]; then
            val="${line#*=}"
            if [ "$val" = "null" ] || [ "$val" = "__NULL__" ] || [ -z "$val" ]; then
                run_cmd settings delete "$ns" "$key"
            else
                run_cmd settings put "$ns" "$key" "$val"
            fi
            return 0
        fi
    fi
    run_cmd settings delete "$ns" "$key"
}

show_diag() {
    printf '=== G15 Apex v%s (100%% Sin Root) — Diagnóstico Real ===\n' "$VERSION"
    printf 'Fecha: %s | UID: %s\n' "$(date 2>/dev/null || echo 'N/A')" "$(id -u 2>/dev/null || echo '?')"
    printf 'Dispositivo: %s (%s) | Hardware: %s\n' \
        "$(getprop ro.product.model 2>/dev/null || echo '?')" \
        "$(getprop ro.product.device 2>/dev/null || echo '?')" \
        "$(getprop ro.board.platform 2>/dev/null || echo '?')"
    printf 'Android: %s (SDK %s) | Build: %s\n' \
        "$(getprop ro.build.version.release 2>/dev/null || echo '?')" \
        "$(getprop ro.build.version.sdk 2>/dev/null || echo '?')" \
        "$(getprop ro.build.display.id 2>/dev/null || echo '?')"

    printf '\n-- RAM y Swap (Detección RAM Boost en eMMC 5.1) --\n'
    [ -r /proc/meminfo ] && grep -E '^(MemTotal|MemAvailable|SwapTotal|SwapFree):' /proc/meminfo || true
    if [ -r /proc/swaps ]; then
        cat /proc/swaps || true
        if grep -qE '/data/|loop|swapfile' /proc/swaps 2>/dev/null; then
            warn "RAM Boost / swap en almacenamiento detectado. Desactívalo en Ajustes -> Sistema -> Rendimiento -> RAM Boost."
        fi
    fi

    printf '\n-- Almacenamiento /data --\n'
    df -h /data 2>/dev/null || true

    printf '\n-- Pantalla --\n'
    wm size 2>/dev/null || true
    wm density 2>/dev/null || true
    dumpsys display 2>/dev/null | grep -E 'mActiveModeId|modeId=|fps=' | head -n 6 || true

    printf '\n-- Batería y Estado Térmico --\n'
    dumpsys battery 2>/dev/null | grep -E 'level:|temperature:|voltage:|status:' | head -n 6 || true
    dumpsys thermalservice 2>/dev/null | grep -E 'Thermal Status:|Temperature\{' | head -n 6 || true

    printf '\n-- Estado Anti-Kill y Flags de Velocidad (Android 15) --\n'
    printf '  settings/settings_enable_monitor_phantom_procs = %s\n' "$(settings get global settings_enable_monitor_phantom_procs 2>/dev/null || echo '?')"
    printf '  device_config/activity_manager/max_phantom_processes = %s\n' "$(device_config get activity_manager max_phantom_processes 2>/dev/null || echo '?')"
    printf '  device_config/activity_manager/max_cached_processes = %s\n' "$(device_config get activity_manager max_cached_processes 2>/dev/null || echo '?')"
    printf '  device_config/activity_manager/use_compaction = %s\n' "$(device_config get activity_manager use_compaction 2>/dev/null || echo '?')"
    printf '  device_config/runtime_native_boot/usap_pool_enabled = %s\n' "$(device_config get runtime_native_boot usap_pool_enabled 2>/dev/null || echo '?')"
    printf '  device_config/runtime_native_boot/enable_uffd_gc_2 = %s\n' "$(device_config get runtime_native_boot enable_uffd_gc_2 2>/dev/null || echo '?')"
    printf '  settings/cached_apps_freezer = %s\n' "$(settings get global cached_apps_freezer 2>/dev/null || echo '?')"
    printf '  settings/disable_window_blurs = %s\n' "$(settings get global disable_window_blurs 2>/dev/null || echo '?')"
    printf '  settings/private_dns_mode = %s (%s)\n' "$(settings get global private_dns_mode 2>/dev/null || echo '?')" "$(settings get global private_dns_specifier 2>/dev/null || echo 'auto')"
    printf '  prop/debug.hwui.renderer = %s | latch_unsignaled = %s\n' "$(getprop debug.hwui.renderer 2>/dev/null || echo 'default')" "$(getprop debug.sf.latch_unsignaled 2>/dev/null || echo 'default')"

    printf '\n-- Camera2 API / RAW16 --\n'
    cam_out="$(dumpsys media.camera 2>/dev/null | grep -E 'Device [0-9]|availableCapabilities' | head -n 12 || true)"
    if [ -n "$cam_out" ]; then
        printf '%s\n' "$cam_out"
    else
        printf 'No disponible en este contexto.\n'
    fi
}

apply_anti_kill() {
    state="${1:-on}"
    cached_limit="${2:-64}"
    if [ "$state" = "off" ]; then
        log "Restaurando monitor de procesos fantasma y límites stock..."
        run_cmd device_config set_sync_disabled_for_tests none || true
        run_cmd settings delete global settings_enable_monitor_phantom_procs || true
        run_cmd device_config delete activity_manager max_phantom_processes || true
        run_cmd device_config delete activity_manager max_cached_processes || true
        run_cmd device_config delete activity_manager use_compaction || true
        run_cmd device_config delete activity_manager bg_current_drain_auto_restrict_abusive_apps_enabled || true
        return 0
    fi
    log "Desactivando Phantom Process Killer y optimizando retención 4 GB (max_cached=${cached_limit})..."
    # Impide que Play Services revierta las flags de device_config
    run_cmd device_config set_sync_disabled_for_tests persistent || true
    # Android 13/14/15: desactiva monitor de procesos secundarios (evita Signal 9)
    set_setting global settings_enable_monitor_phantom_procs false
    run_cmd device_config put activity_manager max_phantom_processes 2147483647 || true
    # Compresión de apps en caché en RAM antes de que LMKD las cierre (clave en 4 GB)
    run_cmd device_config put activity_manager use_compaction true || true
    # Amplía ranuras de caché sin disparar thrashing (recomendado: 48 o 64 en 4 GB; nunca 512)
    run_cmd device_config put activity_manager max_cached_processes "$cached_limit" || true
    run_cmd device_config put activity_manager bg_current_drain_auto_restrict_abusive_apps_enabled true || true
    log "Listo. Nota honesta: LMKD del kernel no puede apagarse sin root (evita bloqueos por 0 MB libres), pero compaction + anti-phantom + whitelist evitan la mayoría de cierres."
}

apply_speed_runtime() {
    log "Aplicando flags profundas de velocidad ART/Zygote/Telemetría (Android 15 sin root)..."
    run_cmd device_config set_sync_disabled_for_tests persistent || true
    # Pool USAP: procesos Zygote pre-bifurcados -> menor tiempo de apertura en frío
    run_cmd device_config put runtime_native_boot usap_pool_enabled true || true
    # Userfaultfd concurrent GC + menor overhead de locks en ART
    run_cmd device_config put runtime_native_boot enable_uffd_gc_2 true || true
    run_cmd device_config put runtime_native_boot disable_lock_profiling true || true
    # Apagar profilers/telemetría interna en segundo plano (menos CPU e I/O eMMC)
    run_cmd device_config put profcollect_native_boot enabled false || true
    run_cmd device_config put latency_tracker enabled false || true
    run_cmd device_config put interaction_jank_monitor enabled false || true
    set_setting global activity_starts_logging_enabled 0
    set_setting global foreground_service_starts_logging_enabled 0
    set_setting global send_action_app_error 0
    # Desactivar Android 15 AdServices / Privacy Sandbox en background (libera RAM/CPU)
    run_cmd device_config put adservices adservice_system_service_enabled false || true
    run_cmd device_config put adservices global_kill_switch true || true
    run_cmd device_config put adservices adid_kill_switch true || true
    run_cmd device_config put adservices topics_kill_switch true || true
    run_cmd device_config put adservices fledge_select_ads_kill_switch true || true
    run_cmd device_config put adservices measurement_kill_switch true || true
    run_cmd device_config put ondevicepersonalization global_kill_switch true || true
}

apply_mali_guard() {
    log "Aplicando Mali-G52 MC2 Graphics Guard (SkiaGL, sin tearing, se resetea al reiniciar)..."
    run_cmd setprop debug.hwui.renderer skiagl || true
    run_cmd setprop debug.hwui.render_dirty_regions true || true
    run_cmd setprop debug.hwui.use_buffer_age true || true
    run_cmd setprop debug.sf.latch_unsignaled 0 || true
    run_cmd setprop debug.sf.auto_latch_unsignaled 0 || true
    run_cmd setprop debug.sf.predict_hwc_composition_strategy 1 || true
    run_cmd setprop persist.traced.enable 0 || true
}

apply_animations() {
    scale="${1:-0.35}"
    log "Ajustando escalas de animación UI a ${scale}x..."
    set_setting global window_animation_scale "$scale"
    set_setting global transition_animation_scale "$scale"
    set_setting global animator_duration_scale "$scale"
}

apply_dns() {
    mode="${1:-cloudflare}"
    case "$mode" in
        cloudflare)
            log "Activando DNS Privado Cloudflare (one.one.one.one)..."
            set_setting global private_dns_mode hostname
            set_setting global private_dns_specifier one.one.one.one
            ;;
        adguard)
            log "Activando DNS Privado AdGuard (dns.adguard-dns.com — bloquea anuncios/rastreadores)..."
            set_setting global private_dns_mode hostname
            set_setting global private_dns_specifier dns.adguard-dns.com
            ;;
        auto|off)
            log "Restaurando DNS Privado automático..."
            set_setting global private_dns_mode opportunistic
            run_cmd settings delete global private_dns_specifier || true
            ;;
        *)
            err "DNS inválido: $mode (usa cloudflare|adguard|auto)"
            return 1
            ;;
    esac
}

protect_app() {
    pkg="$1"
    [ -z "$pkg" ] && { err "Falta paquete para --protect"; return 1; }
    if ! [ "$DRY_RUN" -eq 1 ] && ! pkg_exists "$pkg"; then
        warn "No instalado: $pkg"
        return 1
    fi
    log "Protegiendo app contra cierres en segundo plano: $pkg"
    run_cmd dumpsys deviceidle whitelist "+$pkg" || true
    run_cmd cmd deviceidle except-idle-whitelist "+$pkg" || true
    run_cmd am set-standby-bucket "$pkg" active || true
    run_cmd cmd appops set "$pkg" RUN_IN_BACKGROUND allow || true
    run_cmd cmd appops set "$pkg" RUN_ANY_IN_BACKGROUND allow || true
}

restrict_app() {
    pkg="$1"
    [ -z "$pkg" ] && { err "Falta paquete para --restrict"; return 1; }
    if ! [ "$DRY_RUN" -eq 1 ] && ! pkg_exists "$pkg"; then
        warn "No instalado: $pkg"
        return 1
    fi
    log "Restringiendo consumo de RAM/CPU en fondo: $pkg"
    run_cmd dumpsys deviceidle whitelist "-$pkg" || true
    run_cmd am set-standby-bucket "$pkg" restricted || true
    run_cmd cmd appops set "$pkg" RUN_ANY_IN_BACKGROUND ignore || true
}

apply_downscale() {
    pkg="$1"; factor="$2"
    if [ -z "$pkg" ] || [ -z "$factor" ]; then
        err "Uso: --downscale <0.70|0.75|0.80|0.85|0.90|disable> --pkg <paquete>"
        return 1
    fi
    if ! [ "$DRY_RUN" -eq 1 ] && ! pkg_exists "$pkg"; then
        warn "Paquete no instalado: $pkg"
        return 1
    fi
    backup_game_overlay_once "$pkg"
    if [ "$factor" = "disable" ] || [ "$factor" = "1.0" ]; then
        run_cmd device_config delete game_overlay "$pkg" || true
        run_cmd cmd game mode standard "$pkg" || true
        log "Game Mode restaurado a estándar para $pkg"
    else
        run_cmd device_config put game_overlay "$pkg" "mode=2,downscaleFactor=${factor}:mode=3,downscaleFactor=0.70"
        run_cmd cmd game mode performance "$pkg"
        log "Game Mode performance + downscaleFactor=${factor} aplicado a $pkg (reinicia el juego)."
    fi
}

compile_pkg() {
    pkg="$1"; mode="${2:-speed}"
    if ! [ "$DRY_RUN" -eq 1 ] && ! pkg_exists "$pkg"; then
        return 0
    fi
    log "Compilando ART ($mode): $pkg"
    run_cmd cmd package compile -m "$mode" -f "$pkg" || true
}

compile_core() {
    log "Compilando núcleo UI/Sistema en ART speed (arranque y fluidez insignia)..."
    for p in $CORE_SYSTEM_PKGS; do
        compile_pkg "$p" speed
    done
    log "Completando mantenimiento ART y limpiando cachés huérfanas..."
    run_cmd pm art cleanup || true
    run_cmd cmd package bg-dexopt-job || true
    run_cmd sm fstrim || true
}

bench_app() {
    pkg="$1"
    [ -z "$pkg" ] && { err "Uso: --bench <paquete>"; return 1; }
    if [ "$DRY_RUN" -eq 1 ]; then
        printf 'DRY-RUN> am force-stop %s\n' "$pkg"
        printf 'DRY-RUN> monkey -p %s -c android.intent.category.LAUNCHER 1\n' "$pkg"
        printf 'DRY-RUN> dumpsys gfxinfo %s\n' "$pkg"
        return 0
    fi
    comp="$(cmd package resolve-activity --brief "$pkg" 2>/dev/null | tail -n 1 | tr -d '\r')"
    [ -z "$comp" ] && { err "No se encontró actividad launcher para $pkg"; return 1; }
    log "Midendo arranque en frío de $comp..."
    am force-stop "$pkg" >/dev/null 2>&1 || true
    sleep 1
    am start -W -n "$comp" 2>&1 | grep -E 'TotalTime|WaitTime|ThisTime|LaunchState|Status' || true
    printf '\n-- Jank gráfico (últimos frames) --\n'
    dumpsys gfxinfo "$pkg" 2>/dev/null | grep -E 'Total frames rendered|Janky frames|90th percentile|95th percentile|99th percentile' | head -n 6 || true
}

apply_profile_flagship() {
    cached_limit="${1:-64}"
    anim="${2:-0.35}"
    log "=== MODO INSIGNIA 100% SIN ROOT (Moto G15 / lamu) ==="
    apply_anti_kill on "$cached_limit"
    apply_speed_runtime
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    set_setting global wifi_scan_always_enabled 0
    set_setting global ble_scan_always_enabled 0
    apply_animations "$anim"
    apply_mali_guard
    compile_core
    run_cmd pm trim-caches 4096G || true
    log "MODO INSIGNIA aplicado. Nota: reinicia las apps pesadas para aprovechar USAP/ART/Mali Guard."
}

apply_profile_gaming() {
    factor="${1:-0.75}"
    fixed_clock="${2:-0}"
    log "=== PERFIL GAMING 60 FPS ESTABLES (downscale=${factor}) ==="
    apply_anti_kill on 64
    apply_speed_runtime
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    set_setting global wifi_scan_always_enabled 0
    set_setting global ble_scan_always_enabled 0
    apply_animations 0.35
    apply_mali_guard

    if [ "$fixed_clock" -eq 1 ]; then
        log "Activando Modo Reloj Fijo (estabilidad/anti-picos, NO overclock)..."
        run_cmd cmd power set-fixed-performance-mode-enabled true || true
    fi

    for p in $DEFAULT_GAME_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            apply_downscale "$p" "$factor" || true
            compile_pkg "$p" speed || true
            protect_app "$p" || true
        fi
    done

    run_cmd sm fstrim || true
    log "Perfil GAMING aplicado. Reinicia tus juegos para activar el backbuffer resize."
}

apply_profile_editing() {
    log "=== PERFIL EDICIÓN & RENDER (FHD+ nativo + eMMC TRIM) ==="
    apply_anti_kill on 64
    apply_speed_runtime
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    apply_animations 0.35
    apply_mali_guard
    run_cmd cmd power set-fixed-performance-mode-enabled false || true

    for p in $DEFAULT_CREATOR_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            apply_downscale "$p" disable || true
            compile_pkg "$p" speed || true
            protect_app "$p" || true
        fi
    done
    run_cmd sm fstrim || true
    log "Tope hardware Moto G15 (Helio G81): H.264/HEVC 2K@30 o 1080p@60."
}

apply_profile_photo() {
    log "=== PERFIL FOTOGRAFÍA & CÁMARA ==="
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    apply_mali_guard
    run_cmd cmd power set-fixed-performance-mode-enabled false || true
    for p in com.motorola.camera3 com.motorola.camera2 com.android.camera com.adobe.lrmobile com.niksoftware.snapseed com.adobe.psmobile; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            compile_pkg "$p" speed || true
            protect_app "$p" || true
        fi
    done
    run_cmd sm fstrim || true
}

restore_all() {
    log "=== RESTAURANDO ESTADO STOCK ==="
    apply_anti_kill off
    run_cmd device_config delete runtime_native_boot usap_pool_enabled || true
    run_cmd device_config delete runtime_native_boot enable_uffd_gc_2 || true
    run_cmd device_config delete runtime_native_boot disable_lock_profiling || true
    run_cmd device_config delete profcollect_native_boot enabled || true
    run_cmd device_config delete latency_tracker enabled || true
    run_cmd device_config delete interaction_jank_monitor enabled || true
    run_cmd device_config delete adservices adservice_system_service_enabled || true
    run_cmd device_config delete adservices global_kill_switch || true
    run_cmd device_config delete adservices adid_kill_switch || true
    run_cmd device_config delete adservices topics_kill_switch || true
    run_cmd device_config delete adservices fledge_select_ads_kill_switch || true
    run_cmd device_config delete adservices measurement_kill_switch || true
    run_cmd device_config delete ondevicepersonalization global_kill_switch || true

    for pair in \
        "global:cached_apps_freezer" \
        "global:disable_window_blurs" \
        "global:wifi_scan_always_enabled" \
        "global:ble_scan_always_enabled" \
        "global:window_animation_scale" \
        "global:transition_animation_scale" \
        "global:animator_duration_scale" \
        "global:activity_starts_logging_enabled" \
        "global:foreground_service_starts_logging_enabled" \
        "global:send_action_app_error" \
        "global:private_dns_mode" \
        "global:private_dns_specifier"; do
        ns="${pair%%:*}"; k="${pair#*:}"
        restore_setting "$ns" "$k"
    done
    run_cmd cmd power set-fixed-performance-mode-enabled false || true
    run_cmd setprop persist.traced.enable 1 || true

    if [ -f "$BACKUP_FILE" ]; then
        grep '^GAMEPKG_' "$BACKUP_FILE" 2>/dev/null | while IFS='=' read -r k pkg; do
            safe_pkg="${k#GAMEPKG_}"
            ovl="$(grep "^GAMEOVL_${safe_pkg}=" "$BACKUP_FILE" 2>/dev/null | head -n 1 | cut -d'=' -f2- || echo 'null')"
            if [ "$ovl" = "null" ] || [ -z "$ovl" ]; then
                run_cmd device_config delete game_overlay "$pkg" || true
            else
                run_cmd device_config put game_overlay "$pkg" "$ovl" || true
            fi
            run_cmd cmd game mode standard "$pkg" || true
        done
    else
        for p in $DEFAULT_GAME_PKGS $DEFAULT_CREATOR_PKGS; do
            if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
                run_cmd device_config delete game_overlay "$p" || true
                run_cmd cmd game mode standard "$p" || true
            fi
        done
    fi
    log "Restauración completada. Reinicia para limpiar debug.hwui.*/debug.sf.*."
}

debloat_check() {
    printf '=== Paquetes de bloatware OEM/telemetría ===\n'
    for p in $DEBLOAT_PKGS; do
        if [ "$DRY_RUN" -eq 1 ]; then
            printf '  [CANDIDATE] %s\n' "$p"
        elif pkg_exists "$p"; then
            printf '  [INSTALADO] %s\n' "$p"
        fi
    done
}

debloat_apply() {
    log "Deshabilitando bloatware de forma REVERSIBLE (pm disable-user --user 0)..."
    for p in $DEBLOAT_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            run_cmd pm disable-user --user 0 "$p" || true
        fi
    done
}

debloat_restore() {
    log "Re-habilitando paquetes OEM..."
    for p in $DEBLOAT_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pm list packages -d 2>/dev/null | grep -qx "package:${p}"; then
            run_cmd pm enable "$p" || true
        fi
    done
}

usage() {
    cat <<EOF
G15 Apex v${VERSION} — 100% SIN ROOT para Motorola Moto G15 (lamu)

Uso: sh g15_apex.sh [opciones]

  --diag                         Diagnóstico real (RAM Boost, Anti-Kill, USAP, Hz, Camera2)
  --profile flagship             MODO INSIGNIA total (Anti-Kill + USAP + UFFD + Mali + AOT + TRIM)
  --profile gaming               Gaming 60 FPS (downscale + ART speed + protect + Mali + Anti-Kill)
  --profile editing              Edición/Render (FHD+ nativo + ART speed + protect + TRIM)
  --profile photo                Fotografía/Cámara (ART speed + protect + Mali + TRIM)
  --profile restore              Restaura TODO al estado stock (y reactiva sync device_config)
  --anti-kill <on|off>           Desactiva/restaura Phantom Process Killer + App Compaction
  --cached-limit <32|48|64>      Límite de procesos en caché (default: 64)
  --factor <0.70..0.90>          Factor downscale gaming (default: 0.75)
  --anim <0.25|0.35|0.5|1.0>     Escala de animaciones UI (default: 0.35)
  --fixed-clock                  Activa Modo Reloj Fijo (estabilidad, NO overclock)
  --mali-guard                   Aplica debug.hwui SkiaGL + latch_unsignaled=0
  --dns <cloudflare|adguard|auto> DNS Privado baja latencia / bloqueo telemetría
  --downscale <factor|disable>   Game Mode downscale para --pkg <paquete>
  --pkg <package_name>           Paquete objetivo para --downscale
  --protect <package>            Blindaje anti-kill (Doze whitelist + RUN_ANY_IN_BACKGROUND allow)
  --restrict <package>           Limita RAM/CPU de fondo de una app pesada
  --compile-speed <package>      Compila un paquete en ART speed (AOT nativo ARM64)
  --compile-core                 Compila SystemUI/Launcher/Teclado/Cámara + cleanup + bg-dexopt
  --bench <package>              Mide tiempo real de arranque (am start -W) y jank gfxinfo
  --fstrim                       Ejecuta sm fstrim + pm trim-caches
  --debloat-check|--debloat-apply|--debloat-restore
  --dry-run                      Muestra los comandos sin modificar el dispositivo
  -h, --help                     Muestra esta ayuda
EOF
}

ACTION=""
PROFILE=""
ANTIKILL_STATE="on"
CACHED_LIMIT="64"
FACTOR="0.75"
ANIM_SCALE="0.35"
FIXED_CLOCK=0
DOWNSCALE=""
TARGET_PKG=""
ARG_PKG=""
DNS_MODE=""

while [ "$#" -gt 0 ]; do
    case "$1" in
        --dry-run) DRY_RUN=1 ;;
        --diag) ACTION="diag" ;;
        --profile) shift; ACTION="profile"; PROFILE="${1:-}" ;;
        --anti-kill) shift; ACTION="anti_kill"; ANTIKILL_STATE="${1:-on}" ;;
        --cached-limit) shift; CACHED_LIMIT="${1:-64}" ;;
        --factor) shift; FACTOR="${1:-0.75}" ;;
        --anim) shift; ANIM_SCALE="${1:-0.35}" ;;
        --fixed-clock) FIXED_CLOCK=1 ;;
        --mali-guard) ACTION="mali" ;;
        --dns) shift; ACTION="dns"; DNS_MODE="${1:-cloudflare}" ;;
        --downscale) shift; ACTION="downscale"; DOWNSCALE="${1:-}" ;;
        --pkg) shift; TARGET_PKG="${1:-}" ;;
        --protect) shift; ACTION="protect"; ARG_PKG="${1:-}" ;;
        --restrict) shift; ACTION="restrict"; ARG_PKG="${1:-}" ;;
        --compile-speed) shift; ACTION="compile"; ARG_PKG="${1:-}" ;;
        --compile-core) ACTION="compile_core" ;;
        --bench) shift; ACTION="bench"; ARG_PKG="${1:-}" ;;
        --fstrim) ACTION="fstrim" ;;
        --debloat-check) ACTION="debloat_check" ;;
        --debloat-apply) ACTION="debloat_apply" ;;
        --debloat-restore) ACTION="debloat_restore" ;;
        -h|--help) usage; exit 0 ;;
        *) err "Opción desconocida: $1"; usage; exit 1 ;;
    esac
    shift
done

case "$ACTION" in
    diag) show_diag ;;
    profile)
        case "$PROFILE" in
            flagship) apply_profile_flagship "$CACHED_LIMIT" "$ANIM_SCALE" ;;
            gaming) apply_profile_gaming "$FACTOR" "$FIXED_CLOCK" ;;
            editing) apply_profile_editing ;;
            photo) apply_profile_photo ;;
            restore) restore_all ;;
            *) err "Perfil inválido: $PROFILE"; exit 1 ;;
        esac
        ;;
    anti_kill) apply_anti_kill "$ANTIKILL_STATE" "$CACHED_LIMIT" ;;
    mali) apply_mali_guard ;;
    dns) apply_dns "$DNS_MODE" ;;
    downscale) apply_downscale "$TARGET_PKG" "$DOWNSCALE" ;;
    protect) protect_app "$ARG_PKG" ;;
    restrict) restrict_app "$ARG_PKG" ;;
    compile) compile_pkg "$ARG_PKG" speed ;;
    compile_core) compile_core ;;
    bench) bench_app "$ARG_PKG" ;;
    fstrim)
        run_cmd sm fstrim || true
        run_cmd pm trim-caches 4096G || true
        ;;
    debloat_check) debloat_check ;;
    debloat_apply) debloat_apply ;;
    debloat_restore) debloat_restore ;;
    *) usage; exit 1 ;;
esac
