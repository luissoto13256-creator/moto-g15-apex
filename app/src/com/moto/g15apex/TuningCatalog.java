package com.moto.g15apex;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Curated 100% NO-ROOT tuning catalog engineered for Motorola Moto G15 (lamu / Android 15).
 * Targets Phantom Process Killer, App Compaction, USAP pool, UFFD GC, AdServices, Mali-G52 SkiaGL,
 * Game Mode downscaling, targeted ART AOT compilation, eMMC 5.1 TRIM, and private DNS.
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
        new DebloatEntry("com.taboola.mip", "Live Lock Screen", "Noticias/anuncios en bloqueo"),
        new DebloatEntry("com.ironsource.appcloud.oobe.hutchinson", "App Cloud (ironSource)", "Instalador promocional"),
        new DebloatEntry("com.facebook.system", "Meta App Installer", "Servicio en segundo plano de Meta"),
        new DebloatEntry("com.facebook.appmanager", "Meta App Manager", "Actualizador en segundo plano de Meta"),
        new DebloatEntry("com.facebook.services", "Meta Services", "Telemetría/servicio auxiliar de Meta"),
        new DebloatEntry("com.amazon.appmanager", "Amazon App Manager", "Actualizador Amazon en fondo"),
        new DebloatEntry("com.handmark.expressweather", "1Weather", "Clima promocional"),
        new DebloatEntry("com.inmobi.weather", "InMobi Weather", "Clima con anuncios"),
        new DebloatEntry("com.motorola.spaces", "Family Space", "Opcional; deshabilita si no lo usas")
    );

    public static final List<String> CORE_SYSTEM_PKGS = Arrays.asList(
        "com.android.systemui",
        "com.android.settings",
        "com.motorola.launcher3",
        "com.google.android.inputmethod.latin",
        "com.google.android.webview",
        "com.motorola.camera3",
        "com.motorola.camera2"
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
        new MythEntry("Phantom Process Killer OFF + App Compaction", "REAL · 4 GB", true, false,
            "Desactiva settings_enable_monitor_phantom_procs y activa use_compaction + max_cached_processes 48/64. Evita cierres Signal 9 y comprime apps en caché antes de que LMKD intervenga."),
        new MythEntry("USAP Pool + UFFD GC + AdServices OFF", "REAL · ARRANQUE", true, false,
            "Pre-bifurca procesos Zygote (usap_pool_enabled) para reducir apertura en frío, activa GC concurrente moderno y apaga Privacy Sandbox / telemetría interna en segundo plano."),
        new MythEntry("Game Mode Downscale (0.70x–0.85x)", "REAL · +FPS GPU", true, false,
            "Oficial en Android Developers: recorta carga de píxeles en Mali-G52 MC2 hasta ~44%–51% y reduce hasta 30% carga GPU y 10% consumo."),
        new MythEntry("ART AOT -m speed (Núcleo UI + Apps)", "REAL · FLUIDEZ", true, false,
            "Compila SystemUI, Launcher, teclado, cámara, juegos y editores a código nativo ARM64. Elimina tirones JIT en los 2 núcleos Cortex-A75."),
        new MythEntry("Mali-G52 SkiaGL Guard (latch_unsignaled=0)", "REAL · VIDEO/UI", true, false,
            "Evita tearing diagonal en video y activa renderizado de regiones sucias. Nota: setprop debug.* se reinicia en cada reboot; usa el Quick Settings Tile para reaplicar en 1 toque."),
        new MythEntry("Desactivar RAM Boost (Swap en eMMC 5.1)", "REAL · ALTO (4 GB)", true, false,
            "eMMC 5.1 es ~10x–20x más lenta que LPDDR4X. Quitar la RAM virtual elimina micro-stutters graves y protege el almacenamiento."),
        new MythEntry("¿Se puede apagar LMKD sin root?", "NO · REALIDAD", false, false,
            "LMKD vive en el kernel Linux y NO puede apagarse sin root (además el móvil se congelaría al llegar a 0 MB libres). La solución real es Compaction + Anti-Phantom + Whitelist + Debloat."),
        new MythEntry("max_cached_processes = 512 en 4 GB", "DAÑINO", false, true,
            "Demasiado alto para 4 GB RAM: provoca thrashing y pánicos de memoria. 48–64 es el punto dulce real."),
        new MythEntry("set-fixed-performance-mode-enabled true", "MATIZ · NO ES OC", false, false,
            "Oficial Android Developers: fija un reloj sostenido inferior para estabilidad/benchmark, NO es overclock."),
        new MythEntry("Desbloquear 90 Hz / 120 Hz", "PLACEBO · FALSO", false, false,
            "El panel IPS LCD del Moto G15 está limitado físicamente a 60 Hz."),
        new MythEntry("Overclock CPU/GPU o Turnip/Hexagon", "PLACEBO · FALSO", false, false,
            "Sin root no se toca /sys ni /proc/ppm; Turnip y Hexagon son solo de Qualcomm Snapdragon/Adreno."),
        new MythEntry("Forzar 4x MSAA / Quitar HW Overlays", "DAÑINO", false, true,
            "Satura los 2 núcleos Mali-G52 MC2 @ 820 MHz, baja FPS y eleva calor.")
    );

    private TuningCatalog() {}

    public static String downscaleStats(float factor) {
        int w = Math.round(1080 * factor);
        int h = Math.round(2400 * factor);
        int savedPct = Math.round((1f - (factor * factor)) * 100f);
        return String.format(Locale.US, "%dx%d (-%d%% píxeles GPU)", w, h, savedPct);
    }

    public static String buildAntiKillScript(boolean enable, int cachedLimit, boolean keepFreezer) {
        if (!enable) {
            return "device_config set_sync_disabled_for_tests none\n"
                + "settings delete global settings_enable_monitor_phantom_procs\n"
                + "device_config delete activity_manager max_phantom_processes\n"
                + "device_config delete activity_manager max_cached_processes\n"
                + "device_config delete activity_manager use_compaction\n"
                + "device_config delete activity_manager bg_current_drain_auto_restrict_abusive_apps_enabled\n";
        }
        return "device_config set_sync_disabled_for_tests persistent\n"
            + "settings put global settings_enable_monitor_phantom_procs false\n"
            + "device_config put activity_manager max_phantom_processes 2147483647\n"
            + "device_config put activity_manager use_compaction true\n"
            + "device_config put activity_manager max_cached_processes " + cachedLimit + "\n"
            + "device_config put activity_manager bg_current_drain_auto_restrict_abusive_apps_enabled true\n"
            + "settings put global cached_apps_freezer " + (keepFreezer ? "enabled" : "disabled") + "\n";
    }

    public static String buildSpeedRuntimeScript(boolean disableAdServices) {
        StringBuilder sb = new StringBuilder();
        sb.append("device_config set_sync_disabled_for_tests persistent\n");
        sb.append("device_config put runtime_native_boot usap_pool_enabled true\n");
        sb.append("device_config put runtime_native_boot enable_uffd_gc_2 true\n");
        sb.append("device_config put runtime_native_boot disable_lock_profiling true\n");
        sb.append("device_config put profcollect_native_boot enabled false\n");
        sb.append("device_config put latency_tracker enabled false\n");
        sb.append("device_config put interaction_jank_monitor enabled false\n");
        sb.append("settings put global activity_starts_logging_enabled 0\n");
        sb.append("settings put global foreground_service_starts_logging_enabled 0\n");
        sb.append("settings put global send_action_app_error 0\n");
        if (disableAdServices) {
            sb.append("device_config put adservices adservice_system_service_enabled false\n");
            sb.append("device_config put adservices global_kill_switch true\n");
            sb.append("device_config put adservices adid_kill_switch true\n");
            sb.append("device_config put adservices topics_kill_switch true\n");
            sb.append("device_config put adservices fledge_select_ads_kill_switch true\n");
            sb.append("device_config put adservices measurement_kill_switch true\n");
            sb.append("device_config put ondevicepersonalization global_kill_switch true\n");
        }
        return sb.toString();
    }

    public static String buildMaliGuardScript() {
        return "setprop debug.hwui.renderer skiagl\n"
            + "setprop debug.hwui.render_dirty_regions true\n"
            + "setprop debug.hwui.use_buffer_age true\n"
            + "setprop debug.sf.latch_unsignaled 0\n"
            + "setprop debug.sf.auto_latch_unsignaled 0\n"
            + "setprop debug.sf.predict_hwc_composition_strategy 1\n"
            + "setprop persist.traced.enable 0\n";
    }

    public static String buildAnimScript(String scale) {
        return "settings put global window_animation_scale " + scale + "\n"
            + "settings put global transition_animation_scale " + scale + "\n"
            + "settings put global animator_duration_scale " + scale + "\n";
    }

    public static String buildDnsScript(String mode) {
        if ("cloudflare".equals(mode)) {
            return "settings put global private_dns_mode hostname\n"
                + "settings put global private_dns_specifier one.one.one.one\n";
        }
        if ("adguard".equals(mode)) {
            return "settings put global private_dns_mode hostname\n"
                + "settings put global private_dns_specifier dns.adguard-dns.com\n";
        }
        return "settings put global private_dns_mode opportunistic\n"
            + "settings delete global private_dns_specifier\n";
    }

    public static String buildCoreCompileScript(List<String> corePkgs) {
        StringBuilder sb = new StringBuilder();
        for (String p : corePkgs) {
            sb.append("cmd package compile -m speed -f ").append(p).append("\n");
        }
        sb.append("pm art cleanup\n");
        sb.append("cmd package bg-dexopt-job\n");
        sb.append("sm fstrim\n");
        sb.append("pm trim-caches 4096G\n");
        return sb.toString();
    }

    public static String buildFlagshipScript(int cachedLimit, String animScale, boolean keepFreezer,
                                             boolean disableAdServices, boolean maliGuard, List<String> corePkgs) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildAntiKillScript(true, cachedLimit, keepFreezer));
        sb.append(buildSpeedRuntimeScript(disableAdServices));
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append("settings put global wifi_scan_always_enabled 0\n");
        sb.append("settings put global ble_scan_always_enabled 0\n");
        sb.append(buildAnimScript(animScale));
        if (maliGuard) sb.append(buildMaliGuardScript());
        sb.append(buildCoreCompileScript(corePkgs));
        return sb.toString();
    }

    public static String buildGamingScript(float downscale, boolean fixedClock, int cachedLimit,
                                           String animScale, List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildAntiKillScript(true, cachedLimit, true));
        sb.append(buildSpeedRuntimeScript(true));
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append("settings put global wifi_scan_always_enabled 0\n");
        sb.append("settings put global ble_scan_always_enabled 0\n");
        sb.append(buildAnimScript(animScale));
        sb.append(buildMaliGuardScript());
        if (fixedClock) {
            sb.append("cmd power set-fixed-performance-mode-enabled true\n");
        }
        String fStr = String.format(Locale.US, "%.2f", downscale);
        for (String pkg : packages) {
            sb.append("device_config put game_overlay ").append(pkg)
                .append(" mode=2,downscaleFactor=").append(fStr)
                .append(":mode=3,downscaleFactor=0.70\n");
            sb.append("cmd game mode performance ").append(pkg).append("\n");
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
            sb.append(buildProtectAppScript(pkg));
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildEditingScript(int cachedLimit, List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildAntiKillScript(true, cachedLimit, true));
        sb.append(buildSpeedRuntimeScript(true));
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append(buildMaliGuardScript());
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        for (String pkg : packages) {
            sb.append("device_config delete game_overlay ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd game mode standard ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
            sb.append(buildProtectAppScript(pkg));
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildPhotoScript(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append("settings put global cached_apps_freezer enabled\n");
        sb.append("settings put global disable_window_blurs 1\n");
        sb.append(buildMaliGuardScript());
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        for (String pkg : packages) {
            sb.append("cmd package compile -m speed -f ").append(pkg).append("\n");
            sb.append(buildProtectAppScript(pkg));
        }
        sb.append("sm fstrim\n");
        return sb.toString();
    }

    public static String buildProtectAppScript(String pkg) {
        return "dumpsys deviceidle whitelist +" + pkg + "\n"
            + "cmd deviceidle except-idle-whitelist +" + pkg + "\n"
            + "am set-standby-bucket " + pkg + " active\n"
            + "cmd appops set " + pkg + " RUN_IN_BACKGROUND allow\n"
            + "cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND allow\n";
    }

    public static String buildRestrictAppScript(String pkg) {
        return "dumpsys deviceidle whitelist -" + pkg + "\n"
            + "am set-standby-bucket " + pkg + " restricted\n"
            + "cmd appops set " + pkg + " RUN_ANY_IN_BACKGROUND ignore\n";
    }

    public static String buildDebloatAllScript(List<String> installedDebloat) {
        StringBuilder sb = new StringBuilder();
        for (String p : installedDebloat) {
            sb.append("pm disable-user --user 0 ").append(p).append("\n");
        }
        return sb.toString();
    }

    public static String buildRestoreDebloatScript(List<String> pkgs) {
        StringBuilder sb = new StringBuilder();
        for (String p : pkgs) {
            sb.append("pm enable ").append(p).append(" 2>/dev/null || true\n");
        }
        return sb.toString();
    }

    public static String buildRestoreScript(List<String> packages) {
        StringBuilder sb = new StringBuilder();
        sb.append(buildAntiKillScript(false, 32, true));
        sb.append("device_config delete runtime_native_boot usap_pool_enabled\n");
        sb.append("device_config delete runtime_native_boot enable_uffd_gc_2\n");
        sb.append("device_config delete runtime_native_boot disable_lock_profiling\n");
        sb.append("device_config delete profcollect_native_boot enabled\n");
        sb.append("device_config delete latency_tracker enabled\n");
        sb.append("device_config delete interaction_jank_monitor enabled\n");
        sb.append("device_config delete adservices adservice_system_service_enabled\n");
        sb.append("device_config delete adservices global_kill_switch\n");
        sb.append("device_config delete adservices adid_kill_switch\n");
        sb.append("device_config delete adservices topics_kill_switch\n");
        sb.append("device_config delete adservices fledge_select_ads_kill_switch\n");
        sb.append("device_config delete adservices measurement_kill_switch\n");
        sb.append("device_config delete ondevicepersonalization global_kill_switch\n");
        sb.append("settings delete global cached_apps_freezer\n");
        sb.append("settings put global disable_window_blurs 0\n");
        sb.append("settings put global wifi_scan_always_enabled 1\n");
        sb.append("settings put global ble_scan_always_enabled 1\n");
        sb.append("settings delete global activity_starts_logging_enabled\n");
        sb.append("settings delete global foreground_service_starts_logging_enabled\n");
        sb.append("settings delete global send_action_app_error\n");
        sb.append(buildDnsScript("auto"));
        sb.append(buildAnimScript("1.0"));
        sb.append("cmd power set-fixed-performance-mode-enabled false\n");
        sb.append("setprop persist.traced.enable 1\n");
        for (String pkg : packages) {
            sb.append("device_config delete game_overlay ").append(pkg).append(" 2>/dev/null || true\n");
            sb.append("cmd game mode standard ").append(pkg).append(" 2>/dev/null || true\n");
        }
        return sb.toString();
    }

    public static String buildQuickTileBoostScript() {
        return buildMaliGuardScript()
            + "settings put global disable_window_blurs 1\n"
            + "settings put global cached_apps_freezer enabled\n"
            + "sm fstrim\n";
    }

    public static String buildBenchCommand(String pkg) {
        return "COMP=$(cmd package resolve-activity --brief " + pkg + " | tail -n 1 | tr -d '\\r'); "
            + "am force-stop " + pkg + "; sleep 1; "
            + "am start -W -n \"$COMP\" | grep -E 'TotalTime|WaitTime|ThisTime|LaunchState'; "
            + "dumpsys gfxinfo " + pkg + " | grep -E 'Total frames|Janky frames|90th percentile|95th percentile' | head -n 5";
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
            + "Nota honesta sin root: Motorola desactiva RAW16 en\n"
            + "libmtkcam_metastore.so de fábrica. En stock, usa la cámara\n"
            + "original compilada en ART speed (o apps YUV como OpenCamera).\n"
            + "Desbloquear RAW16 requiere modificar /vendor (no posible sin root).";
    }
}
