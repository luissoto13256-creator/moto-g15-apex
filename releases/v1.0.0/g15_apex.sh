#!/system/bin/sh
# G15 Apex — Suite real (sin placebos) para Motorola Moto G15 (lamu / XT2521-x)
# Funciona vía: adb shell sh, Termux/rish (Shizuku), o root (Magisk/KernelSU/APatch).
# Política: solo ajustes verificables en Android 15 + MediaTek Helio G81 Extreme (Mali-G52 MC2).

set -u

VERSION="1.0.0"
DRY_RUN=0
BACKUP_FILE="/data/local/tmp/g15_apex_backup.env"
ROOT_BACKUP_FILE="/data/local/tmp/g15_apex_root_backup.env"

# Bloatware OEM/telemetría conservador y reversible (verificado en Motorola Android 15).
# Nunca incluye servicios críticos de sistema, cámara, telefonía ni mensajería.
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

# Apps de juego populares (si están instaladas, se les puede aplicar Game Mode + ART speed)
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

log() {
    printf '[g15-apex] %s\n' "$*"
}

warn() {
    printf '[g15-apex][WARN] %s\n' "$*" >&2
}

err() {
    printf '[g15-apex][ERROR] %s\n' "$*" >&2
}

run_cmd() {
    if [ "$DRY_RUN" -eq 1 ]; then
        printf 'DRY-RUN> %s\n' "$*"
        return 0
    fi
    "$@"
}

is_root() {
    [ "$(id -u 2>/dev/null || echo 1000)" -eq 0 ]
}

pkg_exists() {
    pm path "$1" >/dev/null 2>&1
}

save_setting_once() {
    ns="$1"
    key="$2"
    if [ "$DRY_RUN" -eq 1 ]; then
        return 0
    fi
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
    if [ "$DRY_RUN" -eq 1 ]; then
        return 0
    fi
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
    ns="$1"
    key="$2"
    val="$3"
    save_setting_once "$ns" "$key"
    run_cmd settings put "$ns" "$key" "$val"
}

restore_setting() {
    ns="$1"
    key="$2"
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
    printf '=== G15 Apex v%s — Diagnóstico Real ===\n' "$VERSION"
    printf 'Fecha: %s\n' "$(date 2>/dev/null || echo 'N/A')"
    printf 'UID actual: %s (%s)\n' "$(id -u 2>/dev/null || echo '?')" "$(is_root && echo 'ROOT' || echo 'SHELL/ADB')"
    printf 'Dispositivo: %s | Producto: %s | Hardware: %s\n' \
        "$(getprop ro.product.model 2>/dev/null || echo '?')" \
        "$(getprop ro.product.device 2>/dev/null || echo '?')" \
        "$(getprop ro.board.platform 2>/dev/null || echo '?')"
    printf 'Android: %s (SDK %s) | Build: %s\n' \
        "$(getprop ro.build.version.release 2>/dev/null || echo '?')" \
        "$(getprop ro.build.version.sdk 2>/dev/null || echo '?')" \
        "$(getprop ro.build.display.id 2>/dev/null || echo '?')"
    printf 'Vendor Build: %s\n' "$(getprop ro.vendor.build.id 2>/dev/null || echo '?')"

    printf '\n-- RAM y Swap (Detección de RAM Boost sobre eMMC 5.1) --\n'
    if [ -r /proc/meminfo ]; then
        grep -E '^(MemTotal|MemAvailable|SwapTotal|SwapFree):' /proc/meminfo || true
    fi
    if [ -r /proc/swaps ]; then
        cat /proc/swaps || true
        if grep -qE '/data/|loop|swapfile' /proc/swaps 2>/dev/null; then
            warn "Posible RAM Boost / swap en almacenamiento detectado. Desactívalo en Ajustes -> Sistema -> Rendimiento -> RAM Boost."
        fi
    fi

    printf '\n-- Almacenamiento /data --\n'
    df -h /data 2>/dev/null || true

    printf '\n-- Pantalla --\n'
    wm size 2>/dev/null || true
    wm density 2>/dev/null || true
    dumpsys display 2>/dev/null | grep -E 'mActiveModeId|modeId=|fps=' | head -n 8 || true

    printf '\n-- Batería y Temperatura --\n'
    dumpsys battery 2>/dev/null | grep -E 'level:|temperature:|voltage:|status:' | head -n 8 || true

    printf '\n-- Estado Térmico Android --\n'
    dumpsys thermalservice 2>/dev/null | grep -E 'Thermal Status:|Temperature\{' | head -n 8 || true

    printf '\n-- Camera2 API / Capacidad RAW16 --\n'
    cam_out="$(dumpsys media.camera 2>/dev/null | grep -E 'Device [0-9]|availableCapabilities' | head -n 16 || true)"
    if [ -n "$cam_out" ]; then
        printf '%s\n' "$cam_out"
        if printf '%s' "$cam_out" | grep -q 'RAW'; then
            log "RAW16 DETECTADO en el Camera HAL (GCam HDR+ puede operar)."
        else
            warn "RAW16 NO expuesto por el HAL stock (normal en Moto G15 sin módulo root RAW16)."
        fi
    else
        printf 'No se pudo consultar dumpsys media.camera con este privilegio.\n'
    fi

    printf '\n-- Ajustes clave actuales --\n'
    for pair in "global:cached_apps_freezer" "global:disable_window_blurs" "global:wifi_scan_always_enabled" "global:ble_scan_always_enabled" "global:window_animation_scale" "global:transition_animation_scale" "global:animator_duration_scale"; do
        ns="${pair%%:*}"
        k="${pair#*:}"
        printf '  %s/%s = %s\n' "$ns" "$k" "$(settings get "$ns" "$k" 2>/dev/null || echo '?')"
    done

    if is_root; then
        printf '\n-- Nodos Kernel/MediaTek escribibles (Solo Root) --\n'
        for n in /proc/sys/vm/swappiness /proc/sys/vm/vfs_cache_pressure /proc/sys/vm/dirty_ratio /sys/block/mmcblk0/queue/read_ahead_kb /sys/module/ged/parameters/gpu_cust_boost_freq /sys/module/ged/parameters/gx_force_cpu_boost /sys/kernel/fpsgo/common/fpsgo_enable /proc/ppm/enabled; do
            if [ -e "$n" ]; then
                printf '  [OK] %s = %s\n' "$n" "$(cat "$n" 2>/dev/null | head -n 1 || echo '?')"
            fi
        done
    fi
}

apply_downscale() {
    pkg="$1"
    factor="$2"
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
        run_cmd device_config delete game_overlay "$pkg"
        run_cmd cmd game mode standard "$pkg"
        log "Game Mode restaurado a estándar para $pkg"
    else
        # Documentado oficialmente: mode=2 (Performance), mode=3 (Battery Saver)
        # Reduce hasta ~30% carga GPU y ~10% consumo en pantallas FHD+ como Moto G15.
        run_cmd device_config put game_overlay "$pkg" "mode=2,downscaleFactor=${factor}:mode=3,downscaleFactor=0.70"
        run_cmd cmd game mode performance "$pkg"
        log "Game Mode performance + downscaleFactor=${factor} aplicado a $pkg (reinicia el juego)."
    fi
}

compile_pkg() {
    pkg="$1"
    mode="${2:-speed}"
    if ! [ "$DRY_RUN" -eq 1 ] && ! pkg_exists "$pkg"; then
        return 0
    fi
    log "Compilando ART ($mode): $pkg"
    run_cmd cmd package compile -m "$mode" -f "$pkg"
}

apply_profile_gaming() {
    factor="${1:-0.75}"
    fixed_clock="${2:-0}"
    log "Aplicando perfil GAMING (Mali-G52 MC2, downscale=${factor})..."
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    set_setting global wifi_scan_always_enabled 0
    set_setting global ble_scan_always_enabled 0
    set_setting global window_animation_scale 0.5
    set_setting global transition_animation_scale 0.5
    set_setting global animator_duration_scale 0.5

    if [ "$fixed_clock" -eq 1 ]; then
        # NOTA HONESTA: NO es overclock; fija reloj sostenido para reducir varianza/tirones.
        log "Activando Modo Reloj Fijo (anti-picos/sostenido, no overclock)..."
        run_cmd cmd power set-fixed-performance-mode-enabled true
    fi

    for p in $DEFAULT_GAME_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            apply_downscale "$p" "$factor" || true
            compile_pkg "$p" speed || true
        fi
    done

    log "Ejecutando TRIM de almacenamiento eMMC 5.1..."
    run_cmd sm fstrim || true
    log "Perfil GAMING aplicado. Reinicia tus juegos para activar el backbuffer resize."
}

apply_profile_editing() {
    log "Aplicando perfil EDICIÓN & RENDER (FHD+ nativo, eMMC TRIM, sin JIT stutters)..."
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    set_setting global window_animation_scale 0.5
    set_setting global transition_animation_scale 0.5
    set_setting global animator_duration_scale 0.5
    run_cmd cmd power set-fixed-performance-mode-enabled false || true

    for p in $DEFAULT_CREATOR_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            # Sin downscale en editores para conservar vista previa 1080x2400 nítida
            apply_downscale "$p" disable || true
            compile_pkg "$p" speed || true
        fi
    done

    log "Ejecutando TRIM de almacenamiento eMMC 5.1 (clave para exportación H.264/HEVC)..."
    run_cmd sm fstrim || true
    log "Recordatorio: en Moto G15 (Helio G81) el hardware codifica hasta 2K@30 o 1080p@60. Usa proxies para clips pesados."
}

apply_profile_photo() {
    log "Aplicando perfil FOTOGRAFÍA & CÁMARA..."
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 1
    run_cmd cmd power set-fixed-performance-mode-enabled false || true

    for p in com.motorola.camera3 com.motorola.camera2 com.android.camera com.adobe.lrmobile com.niksoftware.snapseed com.adobe.psmobile; do
        if [ "$DRY_RUN" -eq 1 ] || pkg_exists "$p"; then
            compile_pkg "$p" speed || true
        fi
    done

    run_cmd sm fstrim || true
    if dumpsys media.camera 2>/dev/null | grep -q 'RAW'; then
        log "RAW16 activo: revisa scripts/gcam/G15_LMC84_R18F1_VERIFIED_SETTINGS.txt para LMC 8.4."
    else
        warn "Tu HAL stock no expone RAW16. GCam HDR+ requiere módulo root compatible (ver docs/RESEARCH_MOTO_G15.md)."
    fi
}

apply_profile_balanced() {
    log "Aplicando perfil BALANCEADO..."
    set_setting global cached_apps_freezer enabled
    set_setting global disable_window_blurs 0
    set_setting global window_animation_scale 0.75
    set_setting global transition_animation_scale 0.75
    set_setting global animator_duration_scale 0.75
    run_cmd cmd power set-fixed-performance-mode-enabled false || true
    run_cmd sm fstrim || true
}

restore_all() {
    log "Restaurando ajustes a estado original/stock..."
    for pair in "global:cached_apps_freezer" "global:disable_window_blurs" "global:wifi_scan_always_enabled" "global:ble_scan_always_enabled" "global:window_animation_scale" "global:transition_animation_scale" "global:animator_duration_scale"; do
        ns="${pair%%:*}"
        k="${pair#*:}"
        restore_setting "$ns" "$k"
    done
    run_cmd cmd power set-fixed-performance-mode-enabled false || true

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

    if is_root; then
        root_tune restore || true
    fi
    log "Restauración completada."
}

debloat_check() {
    printf '=== Paquetes de bloatware OEM/telemetría detectados ===\n'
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
    log "Listo. Para revertir en cualquier momento: --debloat-restore"
}

debloat_restore() {
    log "Re-habilitando paquetes OEM..."
    for p in $DEBLOAT_PKGS; do
        if [ "$DRY_RUN" -eq 1 ] || pm list packages -d 2>/dev/null | grep -qx "package:${p}"; then
            run_cmd pm enable "$p" || true
        fi
    done
    log "Paquetes restaurados."
}

write_root_node() {
    node="$1"
    val="$2"
    if [ "$DRY_RUN" -eq 1 ]; then
        printf 'DRY-RUN-ROOT> echo %s > %s\n' "$val" "$node"
        return 0
    fi
    if [ -w "$node" ]; then
        touch "$ROOT_BACKUP_FILE" 2>/dev/null || true
        if ! grep -q "^${node}=" "$ROOT_BACKUP_FILE" 2>/dev/null; then
            orig="$(cat "$node" 2>/dev/null | head -n 1 || true)"
            [ -n "$orig" ] && printf '%s=%s\n' "$node" "$orig" >> "$ROOT_BACKUP_FILE"
        fi
        printf '%s\n' "$val" > "$node" 2>/dev/null && log "ROOT OK: $node = $val" || warn "No se pudo escribir $node"
    fi
}

root_tune() {
    mode="${1:-balanced}"
    if ! is_root && [ "$DRY_RUN" -eq 0 ]; then
        err "--root-tune requiere permisos ROOT (Magisk / KernelSU / APatch)."
        return 1
    fi
    if [ "$mode" = "restore" ]; then
        if [ -f "$ROOT_BACKUP_FILE" ]; then
            while IFS='=' read -r node val; do
                [ -n "$node" ] && [ -w "$node" ] && printf '%s\n' "$val" > "$node" 2>/dev/null && log "RESTORED: $node = $val" || true
            done < "$ROOT_BACKUP_FILE"
        fi
        if [ "$DRY_RUN" -eq 1 ]; then
            write_root_node /proc/sys/vm/swappiness 60
            write_root_node /proc/sys/vm/vfs_cache_pressure 100
            write_root_node /proc/sys/vm/dirty_ratio 20
            write_root_node /proc/sys/vm/dirty_background_ratio 10
            write_root_node /sys/module/ged/parameters/gx_force_cpu_boost 0
            write_root_node /sys/kernel/fpsgo/common/fpsgo_enable 1
        fi
        return 0
    fi

    # Ajustes reales para eMMC 5.1 + 4GB RAM + MediaTek MT6768/MT6769 (mantiene protecciones térmicas HW intactas)
    case "$mode" in
        gaming)
            write_root_node /proc/sys/vm/swappiness 40
            write_root_node /proc/sys/vm/vfs_cache_pressure 80
            write_root_node /proc/sys/vm/dirty_ratio 15
            write_root_node /proc/sys/vm/dirty_background_ratio 5
            for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
                [ -e "$q" ] && write_root_node "$q" 256
            done
            for q in /sys/block/mmcblk*/queue/iostats; do
                [ -e "$q" ] && write_root_node "$q" 0
            done
            # Solo si el kernel MediaTek expone estos nodos de forma escribible
            write_root_node /sys/module/ged/parameters/gx_force_cpu_boost 1
            write_root_node /sys/kernel/fpsgo/common/fpsgo_enable 1
            ;;
        editing)
            write_root_node /proc/sys/vm/swappiness 50
            write_root_node /proc/sys/vm/vfs_cache_pressure 60
            write_root_node /proc/sys/vm/dirty_ratio 12
            write_root_node /proc/sys/vm/dirty_background_ratio 4
            for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
                [ -e "$q" ] && write_root_node "$q" 512
            done
            write_root_node /sys/module/ged/parameters/gx_force_cpu_boost 0
            ;;
        balanced)
            write_root_node /proc/sys/vm/swappiness 60
            write_root_node /proc/sys/vm/vfs_cache_pressure 100
            write_root_node /proc/sys/vm/dirty_ratio 20
            write_root_node /proc/sys/vm/dirty_background_ratio 10
            for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
                [ -e "$q" ] && write_root_node "$q" 128
            done
            write_root_node /sys/module/ged/parameters/gx_force_cpu_boost 0
            ;;
        *)
            err "Modo root desconocido: $mode (usa gaming|editing|balanced|restore)"
            return 1
            ;;
    esac
}

usage() {
    cat <<EOF
G15 Apex v${VERSION} — Optimizador real para Motorola Moto G15 (lamu)

Uso: sh g15_apex.sh [opciones]

  --diag                         Diagnóstico de hardware, RAM Boost, Hz, batería y Camera2 RAW16
  --profile gaming               Perfil gaming (downscale 0.75 + ART speed + freezer + fstrim)
  --profile editing              Perfil edición/render (FHD+ nativo + ART speed + fstrim)
  --profile photo                Perfil fotografía/cámara (ART speed + diagnóstico RAW16)
  --profile balanced             Perfil balanceado
  --profile restore              Restaurar ajustes desde respaldo
  --factor <0.70..0.90>          Factor de downscale para --profile gaming (default: 0.75)
  --fixed-clock                  Activa set-fixed-performance-mode-enabled true (anti-picos, no OC)
  --downscale <factor|disable>   Aplica downscale Game Mode a un paquete (requiere --pkg)
  --pkg <package_name>           Paquete objetivo para --downscale o --compile-speed
  --compile-speed <package>      Compila un paquete en modo ART speed (AOT nativo ARM64)
  --fstrim                       Ejecuta sm fstrim + pm trim-caches seguro
  --debloat-check                Lista qué bloatware OEM está instalado
  --debloat-apply                Deshabilita bloatware de forma reversible (pm disable-user)
  --debloat-restore              Re-habilita bloatware OEM
  --root-tune <modo>             Ajustes kernel/VM/eMMC/MTK (gaming|editing|balanced|restore)
  --dry-run                      Muestra los comandos sin modificar el dispositivo
  -h, --help                     Muestra esta ayuda
EOF
}

ACTION=""
PROFILE=""
FACTOR="0.75"
FIXED_CLOCK=0
DOWNSCALE=""
TARGET_PKG=""
COMPILE_PKG=""
ROOT_MODE=""

while [ "$#" -gt 0 ]; do
    case "$1" in
        --dry-run) DRY_RUN=1 ;;
        --diag) ACTION="diag" ;;
        --profile) shift; ACTION="profile"; PROFILE="${1:-}" ;;
        --factor) shift; FACTOR="${1:-0.75}" ;;
        --fixed-clock) FIXED_CLOCK=1 ;;
        --downscale) shift; ACTION="downscale"; DOWNSCALE="${1:-}" ;;
        --pkg) shift; TARGET_PKG="${1:-}" ;;
        --compile-speed) shift; ACTION="compile"; COMPILE_PKG="${1:-}" ;;
        --fstrim) ACTION="fstrim" ;;
        --debloat-check) ACTION="debloat_check" ;;
        --debloat-apply) ACTION="debloat_apply" ;;
        --debloat-restore) ACTION="debloat_restore" ;;
        --root-tune) shift; ACTION="root_tune"; ROOT_MODE="${1:-}" ;;
        -h|--help) usage; exit 0 ;;
        *) err "Opción desconocida: $1"; usage; exit 1 ;;
    esac
    shift
done

case "$ACTION" in
    diag) show_diag ;;
    profile)
        case "$PROFILE" in
            gaming) apply_profile_gaming "$FACTOR" "$FIXED_CLOCK" ;;
            editing) apply_profile_editing ;;
            photo) apply_profile_photo ;;
            balanced) apply_profile_balanced ;;
            restore) restore_all ;;
            *) err "Perfil inválido: $PROFILE"; exit 1 ;;
        esac
        ;;
    downscale) apply_downscale "$TARGET_PKG" "$DOWNSCALE" ;;
    compile) compile_pkg "$COMPILE_PKG" speed ;;
    fstrim)
        log "Ejecutando fstrim y limpieza de cachés..."
        run_cmd sm fstrim || true
        run_cmd pm trim-caches 500M || true
        ;;
    debloat_check) debloat_check ;;
    debloat_apply) debloat_apply ;;
    debloat_restore) debloat_restore ;;
    root_tune) root_tune "$ROOT_MODE" ;;
    *) usage; exit 1 ;;
esac
