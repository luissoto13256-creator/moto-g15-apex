#!/system/bin/sh
MODDIR="${0%/*}"
MODE_FILE="$MODDIR/state/mode"
CUR="$(cat "$MODE_FILE" 2>/dev/null || echo balanced)"

case "$CUR" in
    balanced) NEXT="gaming" ;;
    gaming)   NEXT="editing" ;;
    *)        NEXT="balanced" ;;
esac

echo "[G15 Apex] Cambiando modo: $CUR -> $NEXT"
sh "$MODDIR/service.sh" "$NEXT"
echo "[G15 Apex] Modo activo: $NEXT"
tail -n 10 "$MODDIR/applied.log" 2>/dev/null || true
