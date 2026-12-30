#!/system/bin/sh
MODDIR="${0%/*}"
mkdir -p "$MODDIR/state"
[ -f "$MODDIR/state/mode" ] || echo "balanced" > "$MODDIR/state/mode"
printf '[%s] post-fs-data OK (mode=%s)\n' "$(date 2>/dev/null || echo boot)" "$(cat "$MODDIR/state/mode" 2>/dev/null || echo balanced)" > "$MODDIR/applied.log"
