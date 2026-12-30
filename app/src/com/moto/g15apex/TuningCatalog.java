package com.moto.g15apex;

import java.util.Arrays;
import java.util.List;

/**
 * Curated non-placebo tuning catalog specifically engineered for Motorola Moto G15 (lamu).
 * MediaTek Helio G81 Extreme | Mali-G52 MC2 @ 820 MHz | eMMC 5.1 | 60Hz FHD+ IPS | Android 15.
 */
public final class TuningCatalog {
    public static final class MythEntry {
        public final String title;
        public final String badge;
        public final boolean real;
        public final boolean harmful;
        public final String detail;

        public MythEntry(String title, String badge, boolean real, boolean harmful, String detail) {
            this.title = title;
            this.badge = badge;
            this.real = real;
            this.harmful = harmful;
            this.detail = detail;
        }
    }

    public static final class DebloatEntry {
        public final String pkg;
        public final String label;
        public final String note;

        public DebloatEntry(String pkg, String label, String note) {
            this.pkg = pkg;
            this.label = label;
            this.note = note;
        }
    }

    public static final List<DebloatEntry> SAFE_DEBLOAT = Arrays.asList(
        new DebloatEntry("com.dti.motorola", "Moto App Manager", "Instalador OEM en segundo plano"),
        new DebloatEntry("com.aura.oobe.motorola", "MotoApps (Aura)", "Recomendador/dropper OOBE de apps"),
        new DebloatEntry("com.motorola.brapps", "App Box", "Publicidad/sugerencias de apps"),
        new DebloatEntry("com.motorola.demo", "Retail Mode", "Modo demostración de tienda"),
        new DebloatEntry("com.taboola.mip", "Live Lock Screen", "Noticias/anuncios en pantalla de bloqueo"),
        new DebloatEntry("com.ironsource.appcloud.oobe.hutchinson", "App Cloud (ironSource)", "Instalador promocional"),
        new DebloatEntry("com.facebook.system", "Meta App Installer", "Servicio en segundo plano de Meta"),
        new DebloatEntry("com.facebook.appmanager", "Meta App Manager", "Actualizador en segundo plano de Meta"),
        new DebloatEntry("com.facebook.services", "Meta Services", "Telemetría/servicio auxiliar de Meta"),
        new DebloatEntry("com.amazon.appmanager", "Amazon App Manager", "Proveedor de info/actualizaciones Amazon"),
        new DebloatEntry("com.handmark.expressweather", "1Weather", "App de clima promocional"),
        new DebloatEntry("com.inmobi.weather", "InMobi Weather", "App de clima con anuncios"),
        new DebloatEntry("com.motorola.spaces", "Family Space", "Opcional; deshabilita si no lo usas")
    );

    public static final List<String> KNOWN_GAMES = Arrays.asList(
        "com.dts.freefireth", "com.dts.freefiremax",
        "com.activision.callofduty.shooter", "com.tencent.ig", "com.pubg.imobile",
        "com.mobile.legends", "com.supercell.brawlstars", "com.supercell.clashroyale",
        "com.mojang.minecraftpe", "com.roblox.client", "com.miHoYo.GenshinImpact",
        "com.HoYoverse.hkrpgoversea", "com.epicgames.fortnite", "com.ea.gp.fifamobile",
        "com.ea.game.nfs14_row", "com.axlebolt.standoff2", "com.innersloth.spacemafia"
    );

    public static final List<String> KNOWN_CREATORS = Arrays.asList(
        "com.lemon.lvoverseas", "com.frontrow.vlog", "com.alightcreative.motion",
        "com.nexstreaming.app.kinemasterfree", "com.adobe.lrmobile",
        "com.niksoftware.snapseed", "com.adobe.psmobile",
        "com.motorola.camera3", "com.motorola.camera2", "com.android.camera",
        "com.google.android.apps.photos"
    );

    public static final List<MythEntry> MYTHS = Arrays.asList(
        new MythEntry("Game Mode Downscale (0.70x–0.85x)", "REAL · ALTO", true, false,
            "Oficial en Android Developers: recorta carga de píxeles en Mali-G52 MC2 hasta ~44%–51% y reduce hasta 30% la carga GPU y 10% el consumo."),
        new MythEntry("ART AOT compile -m speed (selectivo)", "REAL · MEDIO-ALTO", true, false,
            "Precompila juegos, editores y cámara a código nativo ARM64. Elimina tirones JIT en los 2 núcleos Cortex-A75 sin llenar la eMMC."),
        new MythEntry("Desactivar RAM Boost (Swap en eMMC 5.1)", "REAL · ALTO (4 GB)", true, false,
            "eMMC 5.1 es ~10x–20x más lenta que LPDDR4X. Usar RAM virtual causa micro-stutters graves y desgasta el almacenamiento."),
        new MythEntry("sm fstrim + Debloat OEM reversible", "REAL · MEDIO", true, false,
            "Mantiene la velocidad de escritura en eMMC (exportar video 1080p60) y libera RAM residente + wakeups en 4 GB."),
        new MythEntry("cached_apps_freezer + sin blurs UI", "REAL · MEDIO", true, false,
            "Congela procesos en segundo plano y quita desenfoques costosos en Mali-G52 MC2."),
        new MythEntry("set-fixed-performance-mode-enabled true", "MATIZ · NO ES OC", false, false,
            "Documentación oficial: NO entrega rendimiento máximo. Fija un reloj sostenido inferior para estabilidad/benchmark y evitar picos."),
        new MythEntry("Desbloquear 90 Hz / 120 Hz", "PLACEBO · FALSO", false, false,
            "El panel IPS LCD del Moto G15 está limitado físicamente a 60 Hz en hardware."),
        new MythEntry("Overclock CPU/GPU sin root", "PLACEBO · FALSO", false, false,
            "SELinux bloquea escrituras a /sys y /proc/ppm desde UID 2000 (shell/ADB). Solo root real puede tocar nodos escribibles."),
        new MythEntry("Forzar 4x MSAA", "DAÑINO", false, true,
            "Multiplica fragment shaders en Mali-G52 MC2 (2 núcleos @ 820 MHz), desplomando FPS y subiendo temperatura."),
        new MythEntry("Desactivar superposiciones HW", "DAÑINO", false, true,
            "Fuerza a la GPU a compositar todas las capas en vez del compositor hardware DPU/HWC."),
        new MythEntry("Drivers Turnip / Hexagon DSP en GCam", "HARDWARE INCORRECTO", false, false,
            "Turnip y Hexagon son exclusivos de Qualcomm Snapdragon/Adreno. Moto G15 es MediaTek Helio G81 + Mali-G52."),
        new MythEntry("Limitar procesos en segundo plano a 0", "DAÑINO", false, true,
            "Obliga al sistema a recargar apps constantemente desde la eMMC 5.1 lenta."),
        new MythEntry("Claves build.prop viejas (debug.sf.hw=1)", "PLACEBO · OBSOLETO", false, false,
            "Ignoradas en Android 15. No aportan mejora alguna.")
    );

    private TuningCatalog() {}

    public static String downscaleStats(float factor) {
        int w = Math.round(1080 * factor);
        int h = Math.round(2400 * factor);
        int savedPct = Math.round((1f - (factor * factor)) * 100f);
        return String.format("%dx%d (-%d%% píxeles GPU)", w, h, savedPct);
    }

    public static String buildGamingScript(float downscale, boolean fixedClock, List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append("settings put global cached_apps_freezer enabled\n");
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append("settings put global wifi_scan_always_enabled 0\n");
        sb.append("settings put global ble_scan_always_enabled 0\n");
        sb.append("settings put global window_animation_scale 0.5\n");
        sb.append("settings put global transition_animation_scale 0.5\n");
        sb.append("settings put global animator_duration_scale 0.5\n");
        if (fixedClock) {
            sb.append("cmd power set-fixed-performance-mode-enabled true\n");
        }
        String fStr = String.format(java.util.Locale.US, "%.2f", downscale);
        for (String pkg : packages) {
            sb.append("device_config put game_overlay ").append(pkg)
                .append(" mode=2,downscaleFactor=").append(fStr)
                .append(":mode=3,downscaleFactor=0.70\n");
            sb.append("cmd game mode performance ").append(pkg).append("\n");
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildEditingScript(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append("settings put global cached_apps_freezer enabled\n");
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append("settings put global window_animation_scale 0.5\n");
        sb.append("settings put global transition_animation_scale 0.5\n");
        sb.append("settings put global animator_duration_scale 0.5\n");
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        for (String pkg : packages) {
            sb.append("device_config delete game_overlay ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd game mode standard ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildPhotoScript(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append("settings put global cached_apps_freezer enabled\n");
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        for (String pkg : packages) {
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildRestoreScript(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append("settings delete global cached_apps_freezer\n");
        sb.append("settings put global disable_window_blurs 0\n");
        sb.append("settings put global wifi_scan_always_enabled 1\n");
        sb.append("settings put global ble_scan_always_enabled 1\n");
        sb.append("settings put global window_animation_scale 1.0\n");
        sb.append("settings put global transition_animation_scale 1.0\n");
        sb.append("settings put global animator_duration_scale 1.0\n");
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        for (String pkg : packages) {
            sb.append("device_config delete game_overlay ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd game mode standard ").append(pkg).append(" 2>/dev/null || true\n");
        }
        return sb.toString();
    }

    public static String verifiedGcamGuide() {
        return "LMC 8.4 R18F1 — Ajustes verificados Moto G15 (lamu)\n"
            + "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━\n"
            + "• RAW format: RAW16 (NO RAW10)\n"
            + "• Hexagon DSP: OFF (solo Qualcomm)\n"
            + "• Black level: 64 (white = 1023)\n"
            + "• High-res viewfinder: ON (1280×960)\n"
            + "  En shared_prefs debe ser STRING:\n"
            + "  <string name=\"pref_vfres_key\">1</string>\n\n"
            + "Requisito: tu Camera HAL debe exponer RAW.\n"
            + "En stock Motorola lo desactiva en libmtkcam_metastore.so.\n"
            + "Solo con root + hash VVTA35.51-153 exacto:\n"
            + "github.com/RchrdAriza/moto-g15-raw";
    }
}
