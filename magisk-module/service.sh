#!/system/bin/sh
MODDIR="${0%/*}"
LOG="$MODDIR/applied.log"
BACKUP="$MODDIR/state/orig_nodes.env"
MODE_FILE="$MODDIR/state/mode"

log() {
    printf '[%s] %s\n' "$(date 2>/dev/null || echo runtime)" "$*" >> "$LOG"
}

save_orig_once() {
    node="$1"
    mkdir -p "$MODDIR/state"
    touch "$BACKUP"
    if ! grep -q "^${node}=" "$BACKUP" 2>/dev/null; then
        val="$(cat "$node" 2>/dev/null | head -n 1 || true)"
        [ -n "$val" ] && printf '%s=%s\n' "$node" "$val" >> "$BACKUP"
    fi
}

apply_node() {
    node="$1"
    val="$2"
    if [ -w "$node" ]; then
        save_orig_once "$node"
        if printf '%s\n' "$val" > "$node" 2>/dev/null; then
            log "OK $node -> $val"
        else
            log "FAIL $node -> $val"
        fi
    else
        log "SKIP (no escribible/inexistente) $node"
    fi
}

# Esperar a que el sistema termine de arrancar si se invoca desde boot
if [ "${1:-}" = "" ]; then
    while [ "$(getprop sys.boot_completed 2>/dev/null || echo 0)" != "1" ]; do
        sleep 2
    done
    sleep 5
fi

MODE="${1:-$(cat "$MODE_FILE" 2>/dev/null || echo balanced)}"
echo "$MODE" > "$MODE_FILE"
log "Aplicando modo: $MODE"

# Mantener protecciones térmicas de hardware intactas en todos los modos.
case "$MODE" in
    gaming)
        apply_node /proc/sys/vm/swappiness 40
        apply_node /proc/sys/vm/vfs_cache_pressure 80
        apply_node /proc/sys/vm/dirty_ratio 15
        apply_node /proc/sys/vm/dirty_background_ratio 5
        for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
            [ -e "$q" ] && apply_node "$q" 256
        done
        for q in /sys/block/mmcblk*/queue/iostats; do
            [ -e "$q" ] && apply_node "$q" 0
        done
        apply_node /sys/module/ged/parameters/gx_force_cpu_boost 1
        apply_node /sys/kernel/fpsgo/common/fpsgo_enable 1
        settings put global cached_apps_freezer enabled 2>/dev/null || true
        settings put global disable_window_blurs 1 2>/dev/null || true
        ;;
    editing)
        apply_node /proc/sys/vm/swappiness 50
        apply_node /proc/sys/vm/vfs_cache_pressure 60
        apply_node /proc/sys/vm/dirty_ratio 12
        apply_node /proc/sys/vm/dirty_background_ratio 4
        for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
            [ -e "$q" ] && apply_node "$q" 512
        done
        for q in /sys/block/mmcblk*/queue/iostats; do
            [ -e "$q" ] && apply_node "$q" 0
        done
        apply_node /sys/module/ged/parameters/gx_force_cpu_boost 0
        settings put global cached_apps_freezer enabled 2>/dev/null || true
        settings put global disable_window_blurs 1 2>/dev/null || true
        sm fstrim 2>/dev/null || true
        ;;
    *)
        MODE="balanced"
        echo "$MODE" > "$MODE_FILE"
        apply_node /proc/sys/vm/swappiness 60
        apply_node /proc/sys/vm/vfs_cache_pressure 100
        apply_node /proc/sys/vm/dirty_ratio 20
        apply_node /proc/sys/vm/dirty_background_ratio 10
        for q in /sys/block/mmcblk*/queue/read_ahead_kb; do
            [ -e "$q" ] && apply_node "$q" 128
        done
        apply_node /sys/module/ged/parameters/gx_force_cpu_boost 0
        settings put global cached_apps_freezer enabled 2>/dev/null || true
        settings put global disable_window_blurs 0 2>/dev/null || true
        ;;
esac

log "Modo activo finalizado: $MODE"
