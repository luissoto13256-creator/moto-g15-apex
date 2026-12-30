#!/system/bin/sh
MODDIR="${0%/*}"
BACKUP="$MODDIR/state/orig_nodes.env"

if [ -f "$BACKUP" ]; then
    while IFS='=' read -r node val; do
        [ -n "$node" ] && [ -w "$node" ] && printf '%s\n' "$val" > "$node" 2>/dev/null || true
    done < "$BACKUP"
fi

settings put global disable_window_blurs 0 2>/dev/null || true
