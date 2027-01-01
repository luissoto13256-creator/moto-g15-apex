package com.moto.g15apex;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import rikka.shizuku.ShizukuBridge;

/**
 * G15 Apex v2.0.0 — 100% NO-ROOT flagship optimization suite for Motorola Moto G15 (lamu / Android 15).
 * Zero INTERNET permission, Shizuku IPC (ADB UID 2000), ADB export, Quick Settings Tile, real benchmarking.
 */
public class MainActivity extends Activity implements ShizukuBridge.StatusListener {
    private static final int REQ_CAMERA = 101;
    private static final int REQ_SHIZUKU = 201;

    private static final int COL_BG = Color.parseColor("#0B0F14");
    private static final int COL_SURFACE = Color.parseColor("#131A22");
    private static final int COL_SURFACE_ALT = Color.parseColor("#19222C");
    private static final int COL_BORDER = Color.parseColor("#223041");
    private static final int COL_TEAL = Color.parseColor("#00E5C4");
    private static final int COL_TEAL_DIM = Color.parseColor("#103834");
    private static final int COL_AMBER = Color.parseColor("#F59E0B");
    private static final int COL_RED = Color.parseColor("#EF4444");
    private static final int COL_GREEN = Color.parseColor("#10B981");
    private static final int COL_BLUE = Color.parseColor("#38BDF8");
    private static final int COL_TEXT = Color.parseColor("#F0F4F8");
    private static final int COL_SUB = Color.parseColor("#9FB0C3");
    private static final int COL_MUTED = Color.parseColor("#6E8196");

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final StringBuilder consoleLog = new StringBuilder();

    private LinearLayout rootLayout;
    private TextView backendBadge;
    private ScrollView contentScroll;
    private LinearLayout contentContainer;
    private LinearLayout navBar;
    private TextView liveConsoleView;

    private int currentTab = 0;
    private float selectedDownscale = 0.75f;
    private String selectedAnim = "0.35";
    private int selectedCachedLimit = 64;
    private boolean keepFreezer = true;
    private boolean disableAdServices = true;
    private boolean applyMaliGuard = true;
    private boolean useFixedClock = false;

    private DeviceDiagnostics.Snapshot lastSnapshot;
    private List<AppInfoHelper.AppItem> cachedApps = new ArrayList<>();
    private ShellExecutor.Backend currentBackend = ShellExecutor.Backend.ADB_ONLY;
    private String flagPhantom = "?";
    private String flagCached = "?";
    private String flagCompaction = "?";
    private String flagUsap = "?";
    private String flagRenderer = "?";
    private String flagDns = "?";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShellUi();
        ShizukuBridge.addListener(this);
        consoleAppend("G15 Apex v2.0.0 — 100% SIN ROOT · Offline · Cero placebos.\n");
        refreshAllAsync();
    }

    @Override
    protected void onDestroy() {
        ShizukuBridge.removeListener(this);
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onStatusChanged() {
        refreshAllAsync();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA) refreshAllAsync();
    }

    private void buildShellUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(COL_BG);

        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                top = sys.top; bottom = sys.bottom; left = sys.left; right = sys.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            rootLayout.setPadding(left, top, right, bottom);
            return insets;
        });

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(COL_SURFACE);
        header.setPadding(dp(16), dp(12), dp(16), dp(12));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        TextView title = makeText("G15 APEX v2.0", 18, COL_TEAL, true);
        title.setLetterSpacing(0.07f);
        titleCol.addView(title);
        titleCol.addView(makeText("100% Sin Root · Moto G15 (lamu) · Android 15", 11, COL_SUB, false));

        backendBadge = makeBadge("DETECTANDO...", COL_AMBER);
        backendBadge.setOnClickListener(v -> handleBackendTap());

        row.addView(titleCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(backendBadge);
        header.addView(row);

        View divTop = new View(this);
        divTop.setBackgroundColor(COL_BORDER);
        header.addView(divTop, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        rootLayout.addView(header);

        contentScroll = new ScrollView(this);
        contentScroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(12), dp(14), dp(18));
        contentScroll.addView(contentContainer);
        rootLayout.addView(contentScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        View divBot = new View(this);
        divBot.setBackgroundColor(COL_BORDER);
        rootLayout.addView(divBot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(COL_SURFACE);
        navBar.setPadding(dp(4), dp(6), dp(4), dp(8));
        rootLayout.addView(navBar);

        setContentView(rootLayout);
        renderNavBar();
        renderCurrentTab();
    }

    private void renderNavBar() {
        navBar.removeAllViews();
        String[] labels = {"Estado", "Insignia", "Anti-Kill", "Apps/ART", "Shell/Bloat"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            boolean active = i == currentTab;
            TextView tab = makeText(labels[i], 10.5f, active ? COL_TEAL : COL_MUTED, active);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(2), dp(9), dp(2), dp(9));
            if (active) tab.setBackground(roundBox(COL_TEAL_DIM, 0, 0, 10));
            tab.setOnClickListener(v -> {
                currentTab = idx;
                renderNavBar();
                renderCurrentTab();
                contentScroll.scrollTo(0, 0);
            });
            navBar.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void refreshAllAsync() {
        executor.execute(() -> {
            ShellExecutor.Backend b = ShellExecutor.detectBackend();
            DeviceDiagnostics.Snapshot snap = DeviceDiagnostics.collect(MainActivity.this);
            List<AppInfoHelper.AppItem> apps = AppInfoHelper.listLaunchableApps(MainActivity.this);
            String ph = "?", ca = "?", co = "?", us = "?", re = "?", dn = "?";
            if (b == ShellExecutor.Backend.SHIZUKU_SHELL) {
                ph = ShellExecutor.queryValue("settings get global settings_enable_monitor_phantom_procs", "?");
                ca = ShellExecutor.queryValue("device_config get activity_manager max_cached_processes", "?");
                co = ShellExecutor.queryValue("device_config get activity_manager use_compaction", "?");
                us = ShellExecutor.queryValue("device_config get runtime_native_boot usap_pool_enabled", "?");
                re = ShellExecutor.queryValue("getprop debug.hwui.renderer", "default");
                dn = ShellExecutor.queryValue("settings get global private_dns_mode", "auto");
            }
            final String fPh = ph, fCa = ca, fCo = co, fUs = us, fRe = re, fDn = dn;
            main.post(() -> {
                currentBackend = b;
                lastSnapshot = snap;
                cachedApps = apps;
                flagPhantom = fPh; flagCached = fCa; flagCompaction = fCo;
                flagUsap = fUs; flagRenderer = fRe; flagDns = fDn;
                updateBackendBadge();
                renderCurrentTab();
            });
        });
    }

    private void updateBackendBadge() {
        if (ShellExecutor.isShizukuWaitingPermission()) {
            backendBadge.setText("SHIZUKU · AUTORIZAR");
            backendBadge.setBackground(roundBox(Color.parseColor("#3B2806"), COL_AMBER, 1, 999));
            backendBadge.setTextColor(COL_AMBER);
        } else if (currentBackend == ShellExecutor.Backend.SHIZUKU_SHELL) {
            backendBadge.setText("SHIZUKU · SIN ROOT");
            backendBadge.setBackground(roundBox(COL_TEAL_DIM, COL_TEAL, 1, 999));
            backendBadge.setTextColor(COL_TEAL);
        } else {
            backendBadge.setText("MODO ADB / SCRIPT");
            backendBadge.setBackground(roundBox(Color.parseColor("#2A2230"), COL_AMBER, 1, 999));
            backendBadge.setTextColor(COL_AMBER);
        }
    }

    private void handleBackendTap() {
        if (ShellExecutor.isShizukuWaitingPermission()) {
            ShizukuBridge.requestPermission(REQ_SHIZUKU);
            return;
        }
        if (currentBackend == ShellExecutor.Backend.ADB_ONLY) {
            new AlertDialog.Builder(this)
                .setTitle("100% Sin Root — Activar Shizuku")
                .setMessage("1. Activa Opciones de desarrollador -> Depuración inalámbrica.\n"
                    + "2. Inicia Shizuku en el teléfono (no necesita PC ni root).\n"
                    + "3. Vuelve a G15 Apex y toca 'SHIZUKU · AUTORIZAR'.\n\n"
                    + "También puedes usar 'Copiar ADB' en cualquier tarjeta para correrlo desde PC.")
                .setPositiveButton("Abrir Shizuku", (d, w) -> {
                    Intent launch = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                    if (launch != null) startActivity(launch);
                    else toast("Shizuku no está instalado.");
                })
                .setNeutralButton("Re-escanear", (d, w) -> refreshAllAsync())
                .setNegativeButton("Cerrar", null)
                .show();
        } else {
            toast("Conectado sin root vía Shizuku (UID 2000).");
        }
    }

    private void renderCurrentTab() {
        contentContainer.removeAllViews();
        liveConsoleView = null;
        switch (currentTab) {
            case 0: renderDashboard(); break;
            case 1: renderFlagshipProfiles(); break;
            case 2: renderAntiKill(); break;
            case 3: renderAppsAndArt(); break;
            case 4: renderShellAndDebloat(); break;
        }
    }

    private void renderDashboard() {
        DeviceDiagnostics.Snapshot s = lastSnapshot;
        if (s == null) {
            contentContainer.addView(makeText("Escaneando hardware real...", 14, COL_SUB, false));
            return;
        }

        // Hero Flagship CTA
        LinearLayout hero = makeCard();
        hero.setBackground(roundBox(Color.parseColor("#0D2627"), COL_TEAL, 1, 14));
        hero.addView(makeText("MODO INSIGNIA · 100% SIN ROOT", 15, COL_TEAL, true));
        hero.addView(spacer(4));
        hero.addView(makeText(
            "Desactiva Phantom Process Killer, activa App Compaction + USAP Pool + UFFD GC, apaga AdServices/Telemetría, aplica Mali-G52 SkiaGL Guard, compila SystemUI/Launcher/Cámara en ART speed y ejecuta TRIM eMMC.",
            12, COL_TEXT, false));
        hero.addView(spacer(10));
        Button heroBtn = makeButton("Activar Modo Insignia Ahora", COL_TEAL, COL_BG);
        heroBtn.setOnClickListener(v -> runScriptBatch("Modo Insignia Total",
            TuningCatalog.buildFlagshipScript(selectedCachedLimit, selectedAnim, keepFreezer,
                disableAdServices, applyMaliGuard, installedCorePackages())));
        hero.addView(heroBtn);
        contentContainer.addView(hero);

        // Hardware Identity
        LinearLayout devCard = makeCard();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(makeText(s.brand.toUpperCase(Locale.US) + " " + s.model, 15, COL_TEXT, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(makeBadge(s.isMotoG15 ? "LAMU OK" : "GENÉRICO", s.isMotoG15 ? COL_TEAL : COL_AMBER));
        devCard.addView(top);
        devCard.addView(spacer(5));
        devCard.addView(makeText(String.format(Locale.US,
            "Codename: %s · %s · Android %s (SDK %d) · %d núcleos\nPantalla: %dx%d @ %.0f Hz (soportadas: %s)\nBatería: %d%% (%s) · %.1f °C · %d mV",
            s.device, s.hardware, s.androidRelease, s.sdkInt, s.cpuCores,
            s.screenW, s.screenH, s.activeHz, TextUtils.isEmpty(s.supportedHz) ? "N/A" : s.supportedHz,
            s.batteryPct, s.batteryStatus, s.batteryTempC, s.batteryVoltageMv), 11.5f, COL_SUB, false));
        contentContainer.addView(devCard);

        // Live Android 15 Flags Card
        LinearLayout flagsCard = makeCard();
        flagsCard.addView(makeText("Estado en Vivo — Flags Anti-Kill & Velocidad", 14, COL_TEXT, true));
        flagsCard.addView(spacer(5));
        flagsCard.addView(makeText(String.format(Locale.US,
            "• Phantom Monitor: %s  (ideal: false)\n"
                + "• App Compaction: %s  (ideal: true)\n"
                + "• max_cached_processes: %s  (ideal: 48–64)\n"
                + "• USAP Pool (arranque rápido): %s  (ideal: true)\n"
                + "• Renderer Mali HWUI: %s  (ideal: skiagl)\n"
                + "• DNS Privado: %s",
            flagPhantom, flagCompaction, flagCached, flagUsap, flagRenderer, flagDns), 11.5f, COL_SUB, false));
        if (currentBackend != ShellExecutor.Backend.SHIZUKU_SHELL) {
            flagsCard.addView(spacer(4));
            flagsCard.addView(makeText("Autoriza Shizuku para leer valores en tiempo real.", 11, COL_AMBER, false));
        }
        contentContainer.addView(flagsCard);

        // RAM & Swap Card
        LinearLayout ramCard = makeCard();
        ramCard.addView(makeText("RAM 4 GB y Almacenamiento eMMC 5.1", 14, COL_TEXT, true));
        ramCard.addView(spacer(6));
        long usedMb = Math.max(0, s.ramTotalMb - s.ramAvailMb);
        int pct = s.ramTotalMb > 0 ? (int) ((usedMb * 100L) / s.ramTotalMb) : 0;
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(pct);
        ramCard.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)));
        ramCard.addView(spacer(5));
        ramCard.addView(makeText(String.format(Locale.US,
            "RAM: %d MB libre / %d MB (%d%% uso) · Swap: %d MB\n/data libre: %d GB / %d GB",
            s.ramAvailMb, s.ramTotalMb, pct, s.swapTotalMb, s.storageFreeGb, s.storageTotalGb), 11.5f, COL_SUB, false));
        if (s.possibleRamBoost) {
            ramCard.addView(spacer(5));
            ramCard.addView(makeText("ALERTA: Swap elevado detectado. Desactiva RAM Boost en Ajustes -> Sistema -> Rendimiento -> RAM Boost.", 11.5f, COL_AMBER, true));
        }
        contentContainer.addView(ramCard);

        // Camera2 card
        LinearLayout camCard = makeCard();
        LinearLayout ch = new LinearLayout(this);
        ch.setOrientation(LinearLayout.HORIZONTAL);
        ch.setGravity(Gravity.CENTER_VERTICAL);
        ch.addView(makeText("Camera2 API / RAW16", 14, COL_TEXT, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ch.addView(makeBadge(s.anyCameraRaw ? "RAW16 ACTIVO" : "RAW BLOQUEADO OEM",
            s.anyCameraRaw ? COL_GREEN : COL_AMBER));
        camCard.addView(ch);
        camCard.addView(spacer(4));
        if (s.cameras.isEmpty()) {
            Button rc = makeSmallButton("Conceder permiso de cámara para inspeccionar", COL_SURFACE_ALT, COL_TEAL);
            rc.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA));
            camCard.addView(rc);
        } else {
            for (DeviceDiagnostics.CameraReport c : s.cameras) {
                camCard.addView(makeText(String.format(Locale.US,
                    "ID %s (%s) · %s · RAW: %s · JPEG máx: %s",
                    c.id, c.facing, c.hwLevel, c.hasRaw ? "SÍ" : "NO", c.maxJpeg), 11, COL_SUB, false));
            }
        }
        contentContainer.addView(camCard);

        Button rb = makeButton("Actualizar diagnóstico en vivo", COL_SURFACE_ALT, COL_TEAL);
        rb.setOnClickListener(v -> refreshAllAsync());
        contentContainer.addView(rb);
    }

    private void renderFlagshipProfiles() {
        // Tuning selectors
        LinearLayout cfg = makeCard();
        cfg.addView(makeText("Ajuste fino de Gaming & Fluidez UI", 14, COL_TEXT, true));
        cfg.addView(spacer(6));
        cfg.addView(makeText("Downscale Backbuffer GPU (Mali-G52 MC2): " + TuningCatalog.downscaleStats(selectedDownscale), 11.5f, COL_TEAL, true));
        cfg.addView(spacer(4));
        cfg.addView(makeChipRow(new String[]{"0.85x", "0.80x", "0.75x", "0.70x"},
            String.format(Locale.US, "%.2fx", selectedDownscale),
            val -> { selectedDownscale = Float.parseFloat(val.replace("x", "")); renderCurrentTab(); }));

        cfg.addView(spacer(8));
        cfg.addView(makeText("Velocidad de animaciones UI (respuesta insignia):", 11.5f, COL_SUB, true));
        cfg.addView(spacer(4));
        cfg.addView(makeChipRow(new String[]{"0.25", "0.35", "0.5", "1.0"}, selectedAnim,
            val -> { selectedAnim = val; renderCurrentTab(); }));

        CheckBox cbAds = new CheckBox(this);
        cbAds.setText("Apagar AdServices / Privacy Sandbox y telemetría interna");
        cbAds.setTextColor(COL_SUB); cbAds.setTextSize(11.5f); cbAds.setChecked(disableAdServices);
        cbAds.setOnCheckedChangeListener((b, c) -> disableAdServices = c);
        cfg.addView(cbAds);

        CheckBox cbMali = new CheckBox(this);
        cbMali.setText("Incluir Mali-G52 SkiaGL Guard (anti-tearing video)");
        cbMali.setTextColor(COL_SUB); cbMali.setTextSize(11.5f); cbMali.setChecked(applyMaliGuard);
        cbMali.setOnCheckedChangeListener((b, c) -> applyMaliGuard = c);
        cfg.addView(cbMali);

        CheckBox cbFixed = new CheckBox(this);
        cbFixed.setText("Modo Reloj Fijo en Gaming (estabilidad, NO overclock)");
        cbFixed.setTextColor(COL_SUB); cbFixed.setTextSize(11.5f); cbFixed.setChecked(useFixedClock);
        cbFixed.setOnCheckedChangeListener((b, c) -> useFixedClock = c);
        cfg.addView(cbFixed);
        contentContainer.addView(cfg);

        List<String> gamePkgs = AppInfoHelper.getInstalledMatching(this, TuningCatalog.KNOWN_GAMES);
        List<String> creatorPkgs = AppInfoHelper.getInstalledMatching(this, TuningCatalog.KNOWN_CREATORS);

        addProfileCard("Modo Insignia Total (Velocidad + Anti-Kill)",
            "Combina Anti-Kill (Phantom OFF + Compaction + " + selectedCachedLimit + "), USAP Pool, UFFD GC, AdServices OFF, Mali Guard, Anim " + selectedAnim + "x, ART Núcleo + cleanup + fstrim.",
            COL_TEAL,
            TuningCatalog.buildFlagshipScript(selectedCachedLimit, selectedAnim, keepFreezer,
                disableAdServices, applyMaliGuard, installedCorePackages()));

        addProfileCard("Gaming Competitivo (60 FPS estables)",
            "Downscale " + String.format(Locale.US, "%.2fx", selectedDownscale) + " + Game Mode performance + ART speed + Proteger juegos (" + gamePkgs.size() + ") + Anti-Kill + Mali Guard.",
            COL_BLUE,
            TuningCatalog.buildGamingScript(selectedDownscale, useFixedClock, selectedCachedLimit, selectedAnim, gamePkgs));

        addProfileCard("Edición & Render (CapCut / VN / Alight / LR)",
            "Vista previa 1080×2400 nativa (sin downscale) + ART speed + Proteger apps (" + creatorPkgs.size() + ") + Anti-Kill + TRIM eMMC.",
            COL_GREEN,
            TuningCatalog.buildEditingScript(selectedCachedLimit, creatorPkgs));

        addProfileCard("Fotografía & Cámara",
            "ART speed + Protección anti-kill en cámara/editores + Mali Guard + fstrim.",
            COL_AMBER,
            TuningCatalog.buildPhotoScript(creatorPkgs));

        // DNS Privado card
        LinearLayout dnsCard = makeCard();
        dnsCard.addView(makeText("DNS Privado (Latencia Gaming y Anti-Rastreadores)", 14, COL_TEXT, true));
        dnsCard.addView(spacer(6));
        LinearLayout drow = new LinearLayout(this);
        drow.setOrientation(LinearLayout.HORIZONTAL);
        Button bCf = makeSmallButton("Cloudflare 1.1.1.1", COL_TEAL, COL_BG);
        bCf.setOnClickListener(v -> runScriptBatch("DNS Cloudflare", TuningCatalog.buildDnsScript("cloudflare")));
        Button bAg = makeSmallButton("AdGuard DNS", COL_GREEN, COL_BG);
        bAg.setOnClickListener(v -> runScriptBatch("DNS AdGuard", TuningCatalog.buildDnsScript("adguard")));
        Button bAu = makeSmallButton("Auto", COL_SURFACE_ALT, COL_TEXT);
        bAu.setOnClickListener(v -> runScriptBatch("DNS Auto", TuningCatalog.buildDnsScript("auto")));
        drow.addView(bCf, weightLp(1f, 6));
        drow.addView(bAg, weightLp(1f, 6));
        drow.addView(bAu, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        dnsCard.addView(drow);
        contentContainer.addView(dnsCard);

        // Quick Settings Tile reminder + Mali Guard button
        addProfileCard("Reaplicar Mali-G52 Guard (Tras reiniciar)",
            "setprop debug.hwui.* se resetea al reiniciar. También puedes añadir el mosaico 'G15 Apex Boost' en los Ajustes Rápidos de Android 15.",
            COL_TEAL, TuningCatalog.buildQuickTileBoostScript());

        addProfileCard("Restaurar Stock (1-Click Undo)",
            "Reactiva sync de device_config, restaura Phantom Monitor, animaciones 1.0x, DNS auto, blurs, game_overlay y Game Mode estándar.",
            COL_RED, TuningCatalog.buildRestoreScript(mergeLists(gamePkgs, creatorPkgs)));
    }

    private void renderAntiKill() {
        LinearLayout card = makeCard();
        card.setBackground(roundBox(Color.parseColor("#18202B"), COL_AMBER, 1, 14));
        card.addView(makeText("Motor Anti-Kill para 4 GB RAM (100% Sin Root)", 15, COL_AMBER, true));
        card.addView(spacer(5));
        card.addView(makeText(
            "Desactiva el Phantom Process Killer (Signal 9), activa App Compaction (comprime apps en caché dentro de RAM antes de que el sistema las cierre) y amplía las ranuras de caché.",
            12, COL_TEXT, false));
        card.addView(spacer(6));
        card.addView(makeText(
            "Límite físico honesto: LMKD del kernel Linux NO puede apagarse sin root (si se apagara, Android se congelaría al llegar a 0 MB). Compaction + Anti-Phantom + Whitelist evitan la mayoría de cierres prematuros.",
            11, COL_SUB, false));
        card.addView(spacer(8));

        card.addView(makeText("Límite de procesos en caché (4 GB recomendado: 48 o 64):", 11.5f, COL_TEAL, true));
        card.addView(spacer(4));
        card.addView(makeChipRow(new String[]{"32", "48", "64"}, String.valueOf(selectedCachedLimit),
            val -> { selectedCachedLimit = Integer.parseInt(val); renderCurrentTab(); }));

        CheckBox cbFrz = new CheckBox(this);
        cbFrz.setText("Activar cached_apps_freezer (congela en RAM sin matar; ideal gaming/batería)");
        cbFrz.setTextColor(COL_SUB); cbFrz.setTextSize(11.5f); cbFrz.setChecked(keepFreezer);
        cbFrz.setOnCheckedChangeListener((b, c) -> keepFreezer = c);
        card.addView(spacer(4));
        card.addView(cbFrz);
        card.addView(spacer(8));

        LinearLayout brow = new LinearLayout(this);
        brow.setOrientation(LinearLayout.HORIZONTAL);
        Button onBtn = makeButton("Activar Anti-Kill", COL_AMBER, COL_BG);
        onBtn.setOnClickListener(v -> runScriptBatch("Anti-Kill ON (" + selectedCachedLimit + ")",
            TuningCatalog.buildAntiKillScript(true, selectedCachedLimit, keepFreezer)));
        Button offBtn = makeButton("Restaurar Stock", COL_SURFACE_ALT, COL_RED);
        offBtn.setOnClickListener(v -> runScriptBatch("Anti-Kill OFF",
            TuningCatalog.buildAntiKillScript(false, 32, true)));
        Button copyBtn = makeSmallButton("Copiar ADB", COL_SURFACE_ALT, COL_TEXT);
        copyBtn.setOnClickListener(v -> copyText("Anti-Kill ADB",
            toAdbCommandBlock(TuningCatalog.buildAntiKillScript(true, selectedCachedLimit, keepFreezer))));
        brow.addView(onBtn, weightLp(1f, 6));
        brow.addView(offBtn, weightLp(1f, 6));
        brow.addView(copyBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(brow);
        contentContainer.addView(card);

        // Per-app Protect / Restrict list
        LinearLayout hdr = makeCard();
        hdr.addView(makeText("Protección por App: No matar vs. Restringir fondo", 14, COL_TEXT, true));
        hdr.addView(spacer(3));
        hdr.addView(makeText("'Proteger' añade la app a la lista blanca Doze, bucket active y RUN_ANY_IN_BACKGROUND allow. 'Restringir' libera su RAM de fondo sin borrarla.", 11, COL_SUB, false));
        contentContainer.addView(hdr);

        int count = 0;
        for (AppInfoHelper.AppItem item : cachedApps) {
            if (count++ >= 50) break;
            LinearLayout ac = makeCard();
            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            tc.addView(makeText(item.label, 13.5f, COL_TEXT, true));
            tc.addView(makeText(item.pkg, 10, COL_MUTED, false));
            head.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (item.isGame) head.addView(makeBadge("JUEGO", COL_TEAL));
            else if (item.isCreator) head.addView(makeBadge("CREACIÓN", COL_GREEN));
            ac.addView(head);
            ac.addView(spacer(6));

            LinearLayout r = new LinearLayout(this);
            r.setOrientation(LinearLayout.HORIZONTAL);
            Button bp = makeSmallButton("Proteger (No matar)", COL_GREEN, COL_BG);
            bp.setOnClickListener(v -> runScriptBatch("Proteger " + item.label, TuningCatalog.buildProtectAppScript(item.pkg)));
            Button br = makeSmallButton("Restringir RAM", COL_SURFACE_ALT, COL_AMBER);
            br.setOnClickListener(v -> runScriptBatch("Restringir " + item.label, TuningCatalog.buildRestrictAppScript(item.pkg)));
            r.addView(bp, weightLp(1f, 6));
            r.addView(br, weightLp(1f, 0));
            ac.addView(r);
            contentContainer.addView(ac);
        }
    }

    private void renderAppsAndArt() {
        // Core ART compilation card
        LinearLayout coreCard = makeCard();
        coreCard.addView(makeText("Turbo de Tiempos de Carga (ART AOT + Cleanup + TRIM)", 14, COL_TEAL, true));
        coreCard.addView(spacer(4));
        List<String> core = installedCorePackages();
        coreCard.addView(makeText("Compila el núcleo crítico (" + core.size() + " paquetes: SystemUI, Launcher, Teclado, Ajustes, WebView, Cámara) en modo nativo ARM64 'speed', limpia basura ART y ejecuta sm fstrim.", 11.5f, COL_SUB, false));
        coreCard.addView(spacer(8));
        LinearLayout cr = new LinearLayout(this);
        cr.setOrientation(LinearLayout.HORIZONTAL);
        Button bCore = makeButton("Compilar Núcleo UI", COL_TEAL, COL_BG);
        bCore.setOnClickListener(v -> runScriptBatch("ART Núcleo UI", TuningCatalog.buildCoreCompileScript(core)));
        Button bCopy = makeButton("Copiar ADB", COL_SURFACE_ALT, COL_TEXT);
        bCopy.setOnClickListener(v -> copyText("ART Núcleo ADB", toAdbCommandBlock(TuningCatalog.buildCoreCompileScript(core))));
        cr.addView(bCore, weightLp(1f, 6));
        cr.addView(bCopy, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        coreCard.addView(cr);
        contentContainer.addView(coreCard);

        // Real Benchmark Summary
        LinearLayout benchCard = makeCard();
        benchCard.addView(makeText("Benchmark Real (Antes vs. Después)", 14, COL_BLUE, true));
        benchCard.addView(spacer(3));
        benchCard.addView(makeText(BenchmarkHelper.readBaselineSummary(this), 11.5f, COL_TEXT, false));
        benchCard.addView(makeText("Pulsa 'Medir ms' en cualquier app para medir am start -W + jank gráfico real.", 11, COL_MUTED, false));
        contentContainer.addView(benchCard);

        int shown = 0;
        for (AppInfoHelper.AppItem item : cachedApps) {
            if (shown++ >= 55) break;
            LinearLayout card = makeCard();
            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            tc.addView(makeText(item.label, 13.5f, COL_TEXT, true));
            tc.addView(makeText(item.pkg, 10, COL_MUTED, false));
            head.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (item.isGame) head.addView(makeBadge("JUEGO", COL_TEAL));
            else if (item.isCreator) head.addView(makeBadge("CREACIÓN", COL_GREEN));
            card.addView(head);
            card.addView(spacer(6));

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            String fStr = String.format(Locale.US, "%.2f", selectedDownscale);
            Button bGame = makeSmallButton("Game " + fStr, COL_TEAL, COL_BG);
            bGame.setOnClickListener(v -> runScriptBatch(item.label + " GameMode",
                "device_config put game_overlay " + item.pkg + " mode=2,downscaleFactor=" + fStr + ":mode=3,downscaleFactor=0.70\n"
                    + "cmd game mode performance " + item.pkg));
            Button bArt = makeSmallButton("ART Speed", COL_SURFACE_ALT, COL_TEXT);
            bArt.setOnClickListener(v -> runScriptBatch(item.label + " ART", "cmd package compile -m speed -f " + item.pkg));
            Button bBench = makeSmallButton("Medir ms", COL_SURFACE_ALT, COL_BLUE);
            bBench.setOnClickListener(v -> runBenchmark(item));
            Button bReset = makeSmallButton("Reset", COL_SURFACE_ALT, COL_RED);
            bReset.setOnClickListener(v -> runScriptBatch(item.label + " Reset",
                "device_config delete game_overlay " + item.pkg + "\ncmd game mode standard " + item.pkg));

            row.addView(bGame, weightLp(1f, 4));
            row.addView(bArt, weightLp(1f, 4));
            row.addView(bBench, weightLp(1f, 4));
            row.addView(bReset, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(row);
            contentContainer.addView(card);
        }
    }

    private void renderShellAndDebloat() {
        // RAM Boost & TRIM
        LinearLayout ramCard = makeCard();
        ramCard.addView(makeText("RAM Boost Guard + TRIM eMMC 5.1", 14, COL_TEXT, true));
        ramCard.addView(spacer(6));
        LinearLayout rr = new LinearLayout(this);
        rr.setOrientation(LinearLayout.HORIZONTAL);
        Button bs = makeButton("Ajustes Sistema", COL_AMBER, COL_BG);
        bs.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)); }
            catch (Throwable t) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        Button bt = makeButton("TRIM + Limpiar Caché", COL_TEAL, COL_BG);
        bt.setOnClickListener(v -> runScriptBatch("TRIM + Cachés", "sm fstrim\npm trim-caches 4096G"));
        rr.addView(bs, weightLp(1f, 8));
        rr.addView(bt, weightLp(1f, 0));
        ramCard.addView(rr);
        contentContainer.addView(ramCard);

        // One-click Debloat OEM
        List<String> installedDebloat = new ArrayList<>();
        for (TuningCatalog.DebloatEntry e : TuningCatalog.SAFE_DEBLOAT) {
            if (AppInfoHelper.isPackageInstalled(this, e.pkg)) installedDebloat.add(e.pkg);
        }
        LinearLayout debHdr = makeCard();
        debHdr.addView(makeText("Debloat OEM Reversible (" + installedDebloat.size() + " detectados)", 14, COL_TEXT, true));
        debHdr.addView(spacer(4));
        debHdr.addView(makeText("Deshabilita telemetría y apps promocionales con pm disable-user --user 0 (reversible al 100%).", 11, COL_SUB, false));
        debHdr.addView(spacer(8));
        LinearLayout dr = new LinearLayout(this);
        dr.setOrientation(LinearLayout.HORIZONTAL);
        Button bAllOff = makeSmallButton("Deshabilitar todo (" + installedDebloat.size() + ")", COL_RED, COL_TEXT);
        bAllOff.setOnClickListener(v -> {
            if (installedDebloat.isEmpty()) { toast("No se detectó bloatware instalado."); return; }
            runScriptBatch("Debloat OEM Total", TuningCatalog.buildDebloatAllScript(installedDebloat));
        });
        Button bAllOn = makeSmallButton("Restaurar todos", COL_SURFACE_ALT, COL_GREEN);
        bAllOn.setOnClickListener(v -> {
            List<String> all = new ArrayList<>();
            for (TuningCatalog.DebloatEntry e : TuningCatalog.SAFE_DEBLOAT) all.add(e.pkg);
            runScriptBatch("Restaurar Bloatware", TuningCatalog.buildRestoreDebloatScript(all));
        });
        dr.addView(bAllOff, weightLp(1f, 6));
        dr.addView(bAllOn, weightLp(1f, 0));
        debHdr.addView(dr);
        contentContainer.addView(debHdr);

        // Live Shizuku Shell Console
        LinearLayout shCard = makeCard();
        shCard.addView(makeText("Consola Shell / Shizuku (Sin Root)", 14, COL_TEXT, true));
        shCard.addView(spacer(6));
        EditText cmdInput = new EditText(this);
        cmdInput.setHint("Ej: dumpsys activity settings | sm fstrim");
        cmdInput.setHintTextColor(COL_MUTED); cmdInput.setTextColor(COL_TEXT);
        cmdInput.setTypeface(Typeface.MONOSPACE); cmdInput.setTextSize(12);
        cmdInput.setBackground(roundBox(COL_BG, COL_BORDER, 1, 8));
        cmdInput.setPadding(dp(10), dp(10), dp(10), dp(10));
        shCard.addView(cmdInput);
        shCard.addView(spacer(6));

        LinearLayout runRow = new LinearLayout(this);
        runRow.setOrientation(LinearLayout.HORIZONTAL);
        Button execBtn = makeButton("Ejecutar", COL_TEAL, COL_BG);
        execBtn.setOnClickListener(v -> {
            String cmd = cmdInput.getText().toString().trim();
            if (!cmd.isEmpty()) runScriptBatch("Shell", cmd);
        });
        Button gcamBtn = makeButton("Guía LMC 8.4", COL_SURFACE_ALT, COL_AMBER);
        gcamBtn.setOnClickListener(v -> new AlertDialog.Builder(this)
            .setTitle("GCam LMC 8.4 R18F1 (Moto G15)")
            .setMessage(TuningCatalog.verifiedGcamGuide())
            .setPositiveButton("Copiar", (d, w) -> copyText("Guía LMC 8.4", TuningCatalog.verifiedGcamGuide()))
            .setNegativeButton("Cerrar", null).show());
        runRow.addView(execBtn, weightLp(1f, 8));
        runRow.addView(gcamBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shCard.addView(runRow);
        shCard.addView(spacer(8));

        HorizontalScrollView phsv = new HorizontalScrollView(this);
        LinearLayout prows = new LinearLayout(this);
        String[][] presets = {
            {"Anti-Kill", "settings get global settings_enable_monitor_phantom_procs; device_config get activity_manager max_phantom_processes; device_config get activity_manager max_cached_processes; device_config get activity_manager use_compaction"},
            {"Flags ART", "device_config get runtime_native_boot usap_pool_enabled; device_config get runtime_native_boot enable_uffd_gc_2; getprop debug.hwui.renderer"},
            {"Swaps", "cat /proc/swaps; free -m"},
            {"Batería", "dumpsys battery | head -n 12"},
            {"RAW Check", "dumpsys media.camera | grep -A1 availableCapabilities | head -n 12"},
            {"Thermal", "dumpsys thermalservice | head -n 16"}
        };
        for (String[] pr : presets) {
            TextView chip = makeText(pr[0], 11, COL_TEAL, true);
            chip.setBackground(roundBox(COL_TEAL_DIM, COL_BORDER, 1, 999));
            chip.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(6);
            chip.setOnClickListener(v -> { cmdInput.setText(pr[1]); runScriptBatch(pr[0], pr[1]); });
            prows.addView(chip, clp);
        }
        phsv.addView(prows);
        shCard.addView(phsv);
        shCard.addView(spacer(8));

        liveConsoleView = makeText(consoleLog.toString(), 11, COL_TEXT, false);
        liveConsoleView.setTypeface(Typeface.MONOSPACE);
        liveConsoleView.setBackground(roundBox(COL_BG, COL_BORDER, 1, 8));
        liveConsoleView.setPadding(dp(10), dp(10), dp(10), dp(10));
        liveConsoleView.setTextIsSelectable(true);
        shCard.addView(liveConsoleView);
        contentContainer.addView(shCard);

        // Anti-Placebo Audit v2.0
        LinearLayout mTitle = makeCard();
        mTitle.addView(makeText("Auditoría Anti-Placebo v2.0 (Verdad vs. Mitos)", 14.5f, COL_TEAL, true));
        contentContainer.addView(mTitle);
        for (TuningCatalog.MythEntry m : TuningCatalog.MYTHS) {
            LinearLayout card = makeCard();
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(makeText(m.title, 12.5f, COL_TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(makeBadge(m.badge, m.real ? COL_GREEN : (m.harmful ? COL_RED : COL_AMBER)));
            card.addView(top);
            card.addView(spacer(4));
            card.addView(makeText(m.detail, 11.5f, COL_SUB, false));
            contentContainer.addView(card);
        }
    }

    private void runBenchmark(AppInfoHelper.AppItem item) {
        if (currentBackend != ShellExecutor.Backend.SHIZUKU_SHELL) {
            copyText("Benchmark " + item.label, toAdbCommandBlock(TuningCatalog.buildBenchCommand(item.pkg)));
            return;
        }
        toast("Midiendo arranque de " + item.label + "...");
        executor.execute(() -> {
            ShellExecutor.Result r = ShellExecutor.exec(TuningCatalog.buildBenchCommand(item.pkg));
            DeviceDiagnostics.Snapshot snap = DeviceDiagnostics.collect(MainActivity.this);
            int ms = BenchmarkHelper.parseTotalTimeMs(r.stdout);
            String cmp = BenchmarkHelper.formatComparison(MainActivity.this, item.pkg, ms, snap.ramAvailMb);
            main.post(() -> {
                consoleAppend("\n$ [BENCH " + item.label + "]\n" + r.stdout + "\n" + cmp + "\n");
                new AlertDialog.Builder(MainActivity.this)
                    .setTitle("Benchmark real — " + item.label)
                    .setMessage(cmp + "\n\nSalida:\n" + r.stdout)
                    .setPositiveButton("Guardar como ANTES", (d, w) -> {
                        if (ms > 0) {
                            BenchmarkHelper.saveBaseline(MainActivity.this, item.pkg, ms, snap.ramAvailMb);
                            toast("Línea base guardada (" + ms + " ms).");
                            renderCurrentTab();
                        } else {
                            toast("No se pudo leer TotalTime.");
                        }
                    })
                    .setNegativeButton("Cerrar", null)
                    .show();
            });
        });
    }

    private void addProfileCard(String title, String desc, int accent, String script) {
        LinearLayout card = makeCard();
        card.addView(makeText(title, 14.5f, accent, true));
        card.addView(spacer(4));
        card.addView(makeText(desc, 11.5f, COL_SUB, false));
        card.addView(spacer(9));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button apply = makeButton("Aplicar ahora", accent, COL_BG);
        apply.setOnClickListener(v -> runScriptBatch(title, script));
        Button copy = makeButton("Copiar ADB", COL_SURFACE_ALT, COL_TEXT);
        copy.setOnClickListener(v -> copyText(title + " (ADB)", toAdbCommandBlock(script)));
        row.addView(apply, weightLp(1f, 8));
        row.addView(copy, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(row);
        contentContainer.addView(card);
    }

    private interface ChipCallback { void onSelect(String val); }

    private View makeChipRow(String[] values, String selected, ChipCallback cb) {
        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        for (String val : values) {
            boolean active = val.equals(selected);
            TextView chip = makeText(val, 12, active ? COL_BG : COL_TEXT, true);
            chip.setBackground(roundBox(active ? COL_TEAL : COL_SURFACE_ALT, active ? COL_TEAL : COL_BORDER, 1, 999));
            chip.setPadding(dp(14), dp(7), dp(14), dp(7));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chip.setOnClickListener(v -> cb.onSelect(val));
            row.addView(chip, lp);
        }
        hsv.addView(row);
        return hsv;
    }

    private List<String> installedCorePackages() {
        List<String> out = new ArrayList<>();
        for (String p : TuningCatalog.CORE_SYSTEM_PKGS) {
            if (AppInfoHelper.isPackageInstalled(this, p)) out.add(p);
        }
        return out;
    }

    private void runScriptBatch(String label, String script) {
        consoleAppend("\n$ [" + label + "]\n");
        if (currentBackend != ShellExecutor.Backend.SHIZUKU_SHELL) {
            String adb = toAdbCommandBlock(script);
            consoleAppend("Shizuku no activo. Comandos ADB listos:\n" + adb + "\n");
            new AlertDialog.Builder(this)
                .setTitle("Shizuku no activo (Sin Root)")
                .setMessage("Inicia Shizuku desde Depuración inalámbrica o copia estos comandos ADB:\n\n" + adb)
                .setPositiveButton("Copiar ADB", (d, w) -> copyText(label, adb))
                .setNegativeButton("Cerrar", null).show();
            return;
        }
        toast("Ejecutando: " + label + "...");
        executor.execute(() -> {
            ShellExecutor.Result res = ShellExecutor.exec(script);
            main.post(() -> {
                StringBuilder msg = new StringBuilder();
                msg.append("[exit=").append(res.exitCode).append(" · ").append(res.durationMs).append("ms]\n");
                if (!res.stdout.isEmpty()) msg.append(res.stdout).append("\n");
                if (!res.stderr.isEmpty()) msg.append("ERR: ").append(res.stderr).append("\n");
                consoleAppend(msg.toString());
                toast(res.ok() ? ("OK: " + label) : ("Revisar log (exit " + res.exitCode + ")"));
                refreshAllAsync();
            });
        });
    }

    private void consoleAppend(String s) {
        consoleLog.append(s);
        if (consoleLog.length() > 16000) consoleLog.delete(0, consoleLog.length() - 12000);
        if (liveConsoleView != null) liveConsoleView.setText(consoleLog.toString());
    }

    private String toAdbCommandBlock(String script) {
        StringBuilder sb = new StringBuilder();
        for (String line : script.split("\n")) {
            String t = line.trim();
            if (!t.isEmpty()) sb.append("adb shell ").append(t).append("\n");
        }
        return sb.toString().trim();
    }

    private void copyText(String label, String text) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText(label, text));
            toast("Copiado: " + label);
        }
    }

    private List<String> mergeLists(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        for (String s : b) if (!out.contains(s)) out.add(s);
        Collections.sort(out);
        return out;
    }

    private void toast(String msg) { Toast.makeText(this, msg, Toast.LENGTH_SHORT).show(); }

    private LinearLayout.LayoutParams weightLp(float w, int marginRightDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
        if (marginRightDp > 0) lp.rightMargin = dp(marginRightDp);
        return lp;
    }

    private LinearLayout makeCard() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(roundBox(COL_SURFACE, COL_BORDER, 1, 12));
        ll.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = dp(10);
        ll.setLayoutParams(lp);
        return ll;
    }

    private TextView makeText(String text, float sp, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(color);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        return tv;
    }

    private TextView makeBadge(String text, int color) {
        TextView tv = makeText(text, 9.5f, color, true);
        tv.setBackground(roundBox(Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)), color, 1, 999));
        tv.setPadding(dp(9), dp(4), dp(9), dp(4));
        return tv;
    }

    private Button makeButton(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setBackground(roundBox(bg, COL_BORDER, 1, 10));
        b.setPadding(dp(12), dp(10), dp(12), dp(10));
        return b;
    }

    private Button makeSmallButton(String text, int bg, int fg) {
        Button b = makeButton(text, bg, fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f);
        b.setPadding(dp(8), dp(7), dp(8), dp(7));
        b.setMinimumHeight(dp(34));
        return b;
    }

    private GradientDrawable roundBox(int fill, int stroke, int strokeDp, int radiusDp) {
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(fill);
        gd.setCornerRadius(dp(radiusDp));
        if (strokeDp > 0) gd.setStroke(dp(strokeDp), stroke);
        return gd;
    }

    private View spacer(int heightDp) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(heightDp)));
        return v;
    }

    private int dp(int v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }
}
