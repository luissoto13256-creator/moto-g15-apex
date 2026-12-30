#!/sbin/sh
SKIPUNZIP=0

DEVICE="$(getprop ro.product.device 2>/dev/null || echo unknown)"
PLATFORM="$(getprop ro.board.platform 2>/dev/null || echo unknown)"

ui_print "*****************************************"
ui_print "  G15 Apex Kernel Guard v1.0.0"
ui_print "  Dispositivo: $DEVICE | Plataforma: $PLATFORM"
ui_print "*****************************************"

case "$DEVICE" in
    lamu|lamul|lamulg)
        ui_print "[OK] Codename Moto G15 verificado ($DEVICE)."
        ;;
    *)
        case "$PLATFORM" in
            mt6768|mt6769*)
                ui_print "[WARN] Plataforma MediaTek compatible ($PLATFORM), pero no es lamu."
                ;;
            *)
                abort "[ABORT] Este módulo está diseñado para Moto G15 (lamu / mt6768-mt6769). Detectado: $DEVICE / $PLATFORM"
                ;;
        esac
        ;;
esac

mkdir -p "$MODPATH/state"
echo "balanced" > "$MODPATH/state/mode"
set_perm_recursive "$MODPATH" 0 0 0755 0644
set_perm "$MODPATH/post-fs-data.sh" 0 0 0755
set_perm "$MODPATH/service.sh" 0 0 0755
set_perm "$MODPATH/action.sh" 0 0 0755
set_perm "$MODPATH/uninstall.sh" 0 0 0755

ui_print "[OK] Instalación completa. Por defecto inicia en modo: balanced"
ui_print "[INFO] Pulsa 'Action' en Magisk/KernelSU para alternar balanced -> gaming -> editing."
ui_print "[INFO] Para desbloquear RAW16/GCam (módulo separado verificado por SHA-256):"
ui_print "       https://github.com/RchrdAriza/moto-g15-raw"
