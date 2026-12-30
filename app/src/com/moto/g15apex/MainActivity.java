package com.moto.g15apex;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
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
 * G15 Apex — Non-placebo system performance tuning suite for Motorola Moto G15 (lamu).
 * 100% offline (no INTERNET permission), supports Shizuku (ADB UID 2000), Root (su), and ADB script export.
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
    private static final int COL_TEXT = Color.parseColor("#F0F4F8");
    private static final int COL_SUB = Color.parseColor("#9FB0C3");
    private static final int COL_MUTED = Color.parseColor("#6E8196");

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final StringBuilder consoleLog = new StringBuilder();

    private LinearLayout rootLayout;
    private LinearLayout headerStatusRow;
    private TextView backendBadge;
    private ScrollView contentScroll;
    private LinearLayout contentContainer;
    private LinearLayout navBar;
    private TextView liveConsoleView;

    private int currentTab = 0;
    private float selectedDownscale = 0.75f;
    private boolean useFixedClock = false;
    private DeviceDiagnostics.Snapshot lastSnapshot;
    private List<AppInfoHelper.AppItem> cachedApps = new ArrayList<>();
    private ShellExecutor.Backend currentBackend = ShellExecutor.Backend.ADB_ONLY;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShellUi();
        ShizukuBridge.addListener(this);
        consoleAppend("G15 Apex v1.0.0 iniciado — 100% offline, cero placebos.\n");
        refreshAllAsync(true);
    }

    @Override
    protected void onDestroy() {
        ShizukuBridge.removeListener(this);
        executor.shutdownNow();
        super.onDestroy();
    }

    @Override
    public void onStatusChanged() {
        refreshBackendAsync();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_CAMERA) {
            refreshAllAsync(false);
        }
    }

    private void buildShellUi() {
        rootLayout = new LinearLayout(this);
        rootLayout.setOrientation(LinearLayout.VERTICAL);
        rootLayout.setBackgroundColor(COL_BG);

        // Edge-to-edge safe inset handling for Android 15
        rootLayout.setOnApplyWindowInsetsListener((v, insets) -> {
            int top, bottom, left, right;
            if (Build.VERSION.SDK_INT >= 30) {
                android.graphics.Insets sys = insets.getInsets(WindowInsets.Type.systemBars());
                top = sys.top;
                bottom = sys.bottom;
                left = sys.left;
                right = sys.right;
            } else {
                top = insets.getSystemWindowInsetTop();
                bottom = insets.getSystemWindowInsetBottom();
                left = insets.getSystemWindowInsetLeft();
                right = insets.getSystemWindowInsetRight();
            }
            rootLayout.setPadding(left, top, right, bottom);
            return insets;
        });

        // Header bar
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setBackgroundColor(COL_SURFACE);
        header.setPadding(dp(16), dp(12), dp(16), dp(12));

        headerStatusRow = new LinearLayout(this);
        headerStatusRow.setOrientation(LinearLayout.HORIZONTAL);
        headerStatusRow.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout titleCol = new LinearLayout(this);
        titleCol.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams titleLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        titleCol.setLayoutParams(titleLp);

        TextView title = makeText("G15 APEX", 19, COL_TEAL, true);
        title.setLetterSpacing(0.08f);
        TextView subtitle = makeText("Suite real para Moto G15 (lamu) · Sin placebos", 11, COL_SUB, false);
        titleCol.addView(title);
        titleCol.addView(subtitle);

        backendBadge = makeBadge("DETECTANDO...", COL_AMBER);
        backendBadge.setOnClickListener(v -> handleBackendTap());

        headerStatusRow.addView(titleCol);
        headerStatusRow.addView(backendBadge);
        header.addView(headerStatusRow);

        View dividerTop = new View(this);
        dividerTop.setBackgroundColor(COL_BORDER);
        header.addView(dividerTop, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));
        rootLayout.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Scrollable body
        contentScroll = new ScrollView(this);
        contentScroll.setFillViewport(true);
        contentContainer = new LinearLayout(this);
        contentContainer.setOrientation(LinearLayout.VERTICAL);
        contentContainer.setPadding(dp(14), dp(12), dp(14), dp(18));
        contentScroll.addView(contentContainer);
        rootLayout.addView(contentScroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Bottom divider + tab bar
        View dividerBot = new View(this);
        dividerBot.setBackgroundColor(COL_BORDER);
        rootLayout.addView(dividerBot, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)));

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setBackgroundColor(COL_SURFACE);
        navBar.setPadding(dp(4), dp(6), dp(4), dp(8));
        rootLayout.addView(navBar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(rootLayout);
        renderNavBar();
        renderCurrentTab();
    }

    private void renderNavBar() {
        navBar.removeAllViews();
        String[] labels = {"Estado", "Perfiles", "Juegos", "RAM/Bloat", "Shell/Mitos"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tab = makeText(labels[i], 11, i == currentTab ? COL_TEAL : COL_MUTED, i == currentTab);
            tab.setGravity(Gravity.CENTER);
            tab.setPadding(dp(4), dp(8), dp(4), dp(8));
            if (i == currentTab) {
                tab.setBackground(roundBox(COL_TEAL_DIM, 0, 0, 10));
            }
            tab.setOnClickListener(v -> {
                currentTab = idx;
                renderNavBar();
                renderCurrentTab();
                contentScroll.scrollTo(0, 0);
            });
            navBar.addView(tab, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
    }

    private void refreshAllAsync(boolean checkRoot) {
        executor.execute(() -> {
            ShellExecutor.Backend b = ShellExecutor.detectBackend(checkRoot);
            DeviceDiagnostics.Snapshot snap = DeviceDiagnostics.collect(MainActivity.this);
            List<AppInfoHelper.AppItem> apps = AppInfoHelper.listLaunchableApps(MainActivity.this);
            main.post(() -> {
                currentBackend = b;
                lastSnapshot = snap;
                cachedApps = apps;
                updateBackendBadge();
                renderCurrentTab();
            });
        });
    }

    private void refreshBackendAsync() {
        executor.execute(() -> {
            ShellExecutor.Backend b = ShellExecutor.detectBackend(true);
            main.post(() -> {
                currentBackend = b;
                updateBackendBadge();
                if (currentTab == 0) renderCurrentTab();
            });
        });
    }

    private void updateBackendBadge() {
        if (ShellExecutor.isShizukuWaitingPermission()) {
            backendBadge.setText("SHIZUKU · AUTORIZAR");
            backendBadge.setBackground(roundBox(Color.parseColor("#3B2806"), COL_AMBER, 1, 999));
            backendBadge.setTextColor(COL_AMBER);
            return;
        }
        switch (currentBackend) {
            case ROOT:
            case SHIZUKU_ROOT:
                backendBadge.setText(currentBackend.label);
                backendBadge.setBackground(roundBox(Color.parseColor("#0B3527"), COL_GREEN, 1, 999));
                backendBadge.setTextColor(COL_GREEN);
                break;
            case SHIZUKU_SHELL:
                backendBadge.setText("SHIZUKU · ADB");
                backendBadge.setBackground(roundBox(COL_TEAL_DIM, COL_TEAL, 1, 999));
                backendBadge.setTextColor(COL_TEAL);
                break;
            default:
                backendBadge.setText("MODO ADB/SCRIPT");
                backendBadge.setBackground(roundBox(Color.parseColor("#2A2230"), COL_AMBER, 1, 999));
                backendBadge.setTextColor(COL_AMBER);
                break;
        }
    }

    private void handleBackendTap() {
        if (ShellExecutor.isShizukuWaitingPermission()) {
            ShizukuBridge.requestPermission(REQ_SHIZUKU);
            return;
        }
        if (currentBackend == ShellExecutor.Backend.ADB_ONLY) {
            new AlertDialog.Builder(this)
                .setTitle("Activar ejecución en el dispositivo")
                .setMessage("Para aplicar ajustes directo desde la APK sin PC:\n\n"
                    + "1. Instala e inicia Shizuku usando Depuración inalámbrica (sin root).\n"
                    + "2. O usa Magisk / KernelSU si tienes root.\n"
                    + "3. Sin ninguno, puedes pulsar 'Copiar ADB' en cualquier perfil y ejecutarlo desde PC o Termux/rish.")
                .setPositiveButton("Abrir Shizuku", (d, w) -> {
                    Intent launch = getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                    if (launch != null) startActivity(launch);
                    else toast("Shizuku no está instalado.");
                })
                .setNeutralButton("Re-escanear", (d, w) -> refreshBackendAsync())
                .setNegativeButton("Cerrar", null)
                .show();
        } else {
            toast("Backend activo: " + currentBackend.label);
        }
    }

    private void renderCurrentTab() {
        contentContainer.removeAllViews();
        liveConsoleView = null;
        switch (currentTab) {
            case 0: renderDashboard(); break;
            case 1: renderProfiles(); break;
            case 2: renderApps(); break;
            case 3: renderRamAndDebloat(); break;
            case 4: renderShellAndMyths(); break;
        }
    }

    private void renderDashboard() {
        DeviceDiagnostics.Snapshot s = lastSnapshot;
        if (s == null) {
            contentContainer.addView(makeText("Escaneando hardware real...", 14, COL_SUB, false));
            return;
        }

        // Device identity card
        LinearLayout devCard = makeCard();
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView modelTv = makeText(s.brand.toUpperCase(Locale.US) + " " + s.model, 16, COL_TEXT, true);
        top.addView(modelTv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(makeBadge(s.isMotoG15 ? "LAMU OK" : "GENÉRICO", s.isMotoG15 ? COL_TEAL : COL_AMBER));
        devCard.addView(top);
        devCard.addView(spacer(6));
        devCard.addView(makeText(String.format(Locale.US,
            "Codename: %s  ·  Plataforma: %s  ·  Android %s (SDK %d)\nCPU: %d núcleos · ABI: %s\nBuild: %s",
            s.device, s.hardware, s.androidRelease, s.sdkInt, s.cpuCores, s.abis, s.buildDisplay),
            12, COL_SUB, false));
        contentContainer.addView(devCard);

        // RAM & eMMC Swap Warning card
        LinearLayout ramCard = makeCard();
        ramCard.addView(makeText("Memoria RAM y Almacenamiento eMMC 5.1", 14, COL_TEXT, true));
        ramCard.addView(spacer(6));
        long usedMb = Math.max(0, s.ramTotalMb - s.ramAvailMb);
        int pct = s.ramTotalMb > 0 ? (int) ((usedMb * 100L) / s.ramTotalMb) : 0;
        ProgressBar pb = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        pb.setMax(100);
        pb.setProgress(pct);
        ramCard.addView(pb, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(10)));
        ramCard.addView(spacer(6));
        ramCard.addView(makeText(String.format(Locale.US,
            "RAM: %d MB libre / %d MB total (%d%% en uso)\nSwap total: %d MB (libre: %d MB)\n/data libre: %d GB / %d GB",
            s.ramAvailMb, s.ramTotalMb, pct, s.swapTotalMb, s.swapFreeMb, s.storageFreeGb, s.storageTotalGb),
            12, COL_SUB, false));
        if (s.possibleRamBoost) {
            ramCard.addView(spacer(6));
            ramCard.addView(makeText(
                "ALERTA: Swap elevado o swap en almacenamiento detectado. Si RAM Boost está activo en tu Moto G15, desactívalo en Ajustes -> Sistema -> Rendimiento -> RAM Boost para eliminar tirones I/O en eMMC 5.1.",
                12, COL_AMBER, true));
        }
        contentContainer.addView(ramCard);

        // Display & Thermal card
        LinearLayout dispCard = makeCard();
        dispCard.addView(makeText("Pantalla y Térmicas", 14, COL_TEXT, true));
        dispCard.addView(spacer(6));
        dispCard.addView(makeText(String.format(Locale.US,
            "Resolución física: %dx%d\nFrecuencia activa: %.0f Hz  |  Soportadas: %s\nBatería: %d%% (%s) · %.1f °C · %d mV",
            s.screenW, s.screenH, s.activeHz,
            TextUtils.isEmpty(s.supportedHz) ? "N/A" : s.supportedHz,
            s.batteryPct, s.batteryStatus, s.batteryTempC, s.batteryVoltageMv),
            12, COL_SUB, false));
        dispCard.addView(spacer(4));
        if (s.activeHz <= 61f && (s.supportedHz == null || !s.supportedHz.contains("90"))) {
            dispCard.addView(makeText(
                "Límite físico verificado: panel de 60 Hz. Cualquier app/script que prometa 90 Hz o 120 Hz es placebo.",
                11, COL_MUTED, false));
        }
        contentContainer.addView(dispCard);

        // Camera2 RAW16 probe
        LinearLayout camCard = makeCard();
        LinearLayout camHead = new LinearLayout(this);
        camHead.setOrientation(LinearLayout.HORIZONTAL);
        camHead.setGravity(Gravity.CENTER_VERTICAL);
        camHead.addView(makeText("Camera2 API / RAW16", 14, COL_TEXT, true),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        camHead.addView(makeBadge(s.anyCameraRaw ? "RAW16 ACTIVO" : "RAW BLOQUEADO",
            s.anyCameraRaw ? COL_GREEN : COL_AMBER));
        camCard.addView(camHead);
        camCard.addView(spacer(6));

        if (s.cameras.isEmpty()) {
            camCard.addView(makeText("Sin datos Camera2. Concede permiso de cámara para leer capacidades reales.", 12, COL_SUB, false));
            Button reqCam = makeButton("Conceder permiso de cámara", COL_TEAL, COL_BG);
            reqCam.setOnClickListener(v -> requestPermissions(new String[]{Manifest.permission.CAMERA}, REQ_CAMERA));
            camCard.addView(spacer(6));
            camCard.addView(reqCam);
        } else {
            for (DeviceDiagnostics.CameraReport c : s.cameras) {
                camCard.addView(makeText(String.format(Locale.US,
                    "ID %s (%s) · %s · RAW: %s · Manual: %s\nJPEG máx: %s · RAW máx: %s · FPS: %s",
                    c.id, c.facing, c.hwLevel, c.hasRaw ? "SÍ" : "NO", c.hasManualSensor ? "SÍ" : "NO",
                    c.maxJpeg, c.maxRaw, c.fpsRanges), 11, COL_SUB, false));
                camCard.addView(spacer(5));
            }
            if (!s.anyCameraRaw) {
                camCard.addView(makeText(
                    "Motorola desactiva RAW16 en libmtkcam_metastore.so de fábrica (por eso GCam falla sin root). Mira 'Shell/Mitos' para la guía verificada LMC 8.4 + módulo root.",
                    11, COL_AMBER, false));
            }
        }
        contentContainer.addView(camCard);

        Button refreshBtn = makeButton("Actualizar diagnóstico real", COL_SURFACE_ALT, COL_TEAL);
        refreshBtn.setOnClickListener(v -> refreshAllAsync(true));
        contentContainer.addView(refreshBtn);
    }

    private void renderProfiles() {
        // Downscale selector card
        LinearLayout dsCard = makeCard();
        dsCard.addView(makeText("Resolución Backbuffer Gaming (Mali-G52 MC2)", 14, COL_TEXT, true));
        dsCard.addView(spacer(4));
        dsCard.addView(makeText(
            "Impacto real #1 sin root: reduce los píxeles que renderiza la GPU de 2 núcleos @ 820 MHz.",
            12, COL_SUB, false));
        dsCard.addView(spacer(8));

        HorizontalScrollView hsv = new HorizontalScrollView(this);
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        float[] factors = {0.85f, 0.80f, 0.75f, 0.70f};
        for (float f : factors) {
            boolean active = Math.abs(f - selectedDownscale) < 0.005f;
            TextView chip = makeText(String.format(Locale.US, "%.2fx", f), 12, active ? COL_BG : COL_TEXT, true);
            chip.setBackground(roundBox(active ? COL_TEAL : COL_SURFACE_ALT, active ? COL_TEAL : COL_BORDER, 1, 999));
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = dp(8);
            chip.setOnClickListener(v -> {
                selectedDownscale = f;
                renderCurrentTab();
            });
            chips.addView(chip, lp);
        }
        hsv.addView(chips);
        dsCard.addView(hsv);
        dsCard.addView(spacer(6));
        dsCard.addView(makeText("Moto G15 (1080×2400): " + TuningCatalog.downscaleStats(selectedDownscale), 12, COL_TEAL, true));

        CheckBox fixedCb = new CheckBox(this);
        fixedCb.setText("Incluir Modo Reloj Fijo (anti-picos/estabilidad, NO overclock)");
        fixedCb.setTextColor(COL_SUB);
        fixedCb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        fixedCb.setChecked(useFixedClock);
        fixedCb.setOnCheckedChangeListener((b, c) -> useFixedClock = c);
        dsCard.addView(spacer(4));
        dsCard.addView(fixedCb);
        contentContainer.addView(dsCard);

        List<String> gamePkgs = AppInfoHelper.getInstalledMatching(this, TuningCatalog.KNOWN_GAMES);
        List<String> creatorPkgs = AppInfoHelper.getInstalledMatching(this, TuningCatalog.KNOWN_CREATORS);

        addProfileCard("Gaming Competitivo (60 FPS estables)",
            "Game Mode performance + downscale " + String.format(Locale.US, "%.2f", selectedDownscale)
                + " + ART speed en juegos detectados (" + gamePkgs.size() + ") + freezer + sin escaneo Wi-Fi/BLE + fstrim.",
            COL_TEAL,
            TuningCatalog.buildGamingScript(selectedDownscale, useFixedClock, gamePkgs));

        addProfileCard("Edición & Render (CapCut / VN / Alight / LR)",
            "Conserva vista previa FHD+ nativa (sin downscale) + ART speed en editores (" + creatorPkgs.size()
                + ") + sin blurs + fstrim para escrituras eMMC 5.1 sostenidas.",
            COL_GREEN,
            TuningCatalog.buildEditingScript(creatorPkgs));

        addProfileCard("Fotografía & Cámara",
            "Precompila cámara stock y editores foto en ART speed + fstrim + sin blurs. "
                + (lastSnapshot != null && lastSnapshot.anyCameraRaw ? "RAW16 detectado." : "HAL stock sin RAW16."),
            COL_AMBER,
            TuningCatalog.buildPhotoScript(creatorPkgs));

        addProfileCard("Restaurar Stock (1-Click Undo)",
            "Revierte game_overlay, Game Mode, fixed-performance-mode, escalas de animación y blurs.",
            COL_RED,
            TuningCatalog.buildRestoreScript(mergeLists(gamePkgs, creatorPkgs)));
    }

    private void addProfileCard(String title, String desc, int accent, String script) {
        LinearLayout card = makeCard();
        card.addView(makeText(title, 15, accent, true));
        card.addView(spacer(4));
        card.addView(makeText(desc, 12, COL_SUB, false));
        card.addView(spacer(10));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button apply = makeButton("Aplicar ahora", accent, COL_BG);
        apply.setOnClickListener(v -> runScriptBatch(title, script));
        Button copy = makeButton("Copiar ADB", COL_SURFACE_ALT, COL_TEXT);
        copy.setOnClickListener(v -> copyText(title + " (ADB)", toAdbCommandBlock(script)));

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.rightMargin = dp(8);
        row.addView(apply, lp1);
        row.addView(copy, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        card.addView(row);
        contentContainer.addView(card);
    }

    private void renderApps() {
        LinearLayout intro = makeCard();
        intro.addView(makeText("Gestión por App (Game Mode + ART AOT)", 14, COL_TEXT, true));
        intro.addView(spacer(4));
        intro.addView(makeText("Downscale activo para botones rápidos: " + String.format(Locale.US, "%.2fx", selectedDownscale)
            + " (" + TuningCatalog.downscaleStats(selectedDownscale) + "). Cambia el factor en la pestaña 'Perfiles'.",
            12, COL_SUB, false));
        contentContainer.addView(intro);

        if (cachedApps.isEmpty()) {
            contentContainer.addView(makeText("No se encontraron apps.", 13, COL_SUB, false));
            return;
        }

        int shown = 0;
        for (AppInfoHelper.AppItem item : cachedApps) {
            if (shown >= 60) break;
            shown++;
            LinearLayout card = makeCard();
            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout txtCol = new LinearLayout(this);
            txtCol.setOrientation(LinearLayout.VERTICAL);
            txtCol.addView(makeText(item.label, 14, COL_TEXT, true));
            txtCol.addView(makeText(item.pkg, 10, COL_MUTED, false));
            head.addView(txtCol, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            if (item.isGame) head.addView(makeBadge("JUEGO", COL_TEAL));
            else if (item.isCreator) head.addView(makeBadge("CREACIÓN", COL_GREEN));
            card.addView(head);
            card.addView(spacer(8));

            LinearLayout btnRow = new LinearLayout(this);
            btnRow.setOrientation(LinearLayout.HORIZONTAL);
            String fStr = String.format(Locale.US, "%.2f", selectedDownscale);

            Button bGame = makeSmallButton("Game " + fStr, COL_TEAL, COL_BG);
            bGame.setOnClickListener(v -> runScriptBatch(item.label + " GameMode",
                "device_config put game_overlay " + item.pkg + " mode=2,downscaleFactor=" + fStr + ":mode=3,downscaleFactor=0.70\n"
                    + "cmd game mode performance " + item.pkg));

            Button bArt = makeSmallButton("ART Speed", COL_SURFACE_ALT, COL_TEXT);
            bArt.setOnClickListener(v -> runScriptBatch(item.label + " ART",
                "cmd package compile -m speed -f " + item.pkg));

            Button bReset = makeSmallButton("Reset", COL_SURFACE_ALT, COL_RED);
            bReset.setOnClickListener(v -> runScriptBatch(item.label + " Reset",
                "device_config delete game_overlay " + item.pkg + "\ncmd game mode standard " + item.pkg));

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp.rightMargin = dp(6);
            btnRow.addView(bGame, lp);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            lp2.rightMargin = dp(6);
            btnRow.addView(bArt, lp2);
            btnRow.addView(bReset, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            card.addView(btnRow);
            contentContainer.addView(card);
        }
    }

    private void renderRamAndDebloat() {
        LinearLayout ramCard = makeCard();
        ramCard.addView(makeText("Guardia RAM Boost + eMMC 5.1", 14, COL_TEXT, true));
        ramCard.addView(spacer(4));
        ramCard.addView(makeText(
            "En Moto G15 (4 GB LPDDR4X + eMMC 5.1), desactivar RAM Boost evita paginación al almacenamiento lento. Usa también TRIM periódico antes de exportar video o jugar.",
            12, COL_SUB, false));
        ramCard.addView(spacer(8));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        Button bSettings = makeButton("Abrir Ajustes Sistema", COL_AMBER, COL_BG);
        bSettings.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_DEVICE_INFO_SETTINGS)); }
            catch (Throwable t) { startActivity(new Intent(Settings.ACTION_SETTINGS)); }
        });
        Button bTrim = makeButton("TRIM eMMC", COL_TEAL, COL_BG);
        bTrim.setOnClickListener(v -> runScriptBatch("TRIM + Cachés", "sm fstrim\npm trim-caches 500M"));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = dp(8);
        row.addView(bSettings, lp);
        row.addView(bTrim, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        ramCard.addView(row);
        contentContainer.addView(ramCard);

        LinearLayout header = makeCard();
        header.addView(makeText("Debloat OEM Reversible (Motorola Android 15)", 14, COL_TEXT, true));
        header.addView(spacer(4));
        header.addView(makeText("Usa pm disable-user --user 0 (100% reversible con pm enable). Nunca toca cámara, telefonía ni mensajería.", 11, COL_SUB, false));
        contentContainer.addView(header);

        int installedCount = 0;
        for (TuningCatalog.DebloatEntry e : TuningCatalog.SAFE_DEBLOAT) {
            boolean inst = AppInfoHelper.isPackageInstalled(this, e.pkg);
            if (inst) installedCount++;
            LinearLayout card = makeCard();
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout tc = new LinearLayout(this);
            tc.setOrientation(LinearLayout.VERTICAL);
            tc.addView(makeText(e.label, 14, inst ? COL_TEXT : COL_MUTED, true));
            tc.addView(makeText(e.pkg + " · " + e.note, 11, COL_SUB, false));
            top.addView(tc, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            top.addView(makeBadge(inst ? "INSTALADO" : "NO PRESENTE", inst ? COL_AMBER : COL_MUTED));
            card.addView(top);
            if (inst) {
                card.addView(spacer(8));
                LinearLayout brow = new LinearLayout(this);
                brow.setOrientation(LinearLayout.HORIZONTAL);
                Button off = makeSmallButton("Deshabilitar", COL_RED, COL_TEXT);
                off.setOnClickListener(v -> runScriptBatch("Deshabilitar " + e.label, "pm disable-user --user 0 " + e.pkg));
                Button on = makeSmallButton("Re-habilitar", COL_SURFACE_ALT, COL_GREEN);
                on.setOnClickListener(v -> runScriptBatch("Re-habilitar " + e.label, "pm enable " + e.pkg));
                LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                l1.rightMargin = dp(8);
                brow.addView(off, l1);
                brow.addView(on, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
                card.addView(brow);
            }
            contentContainer.addView(card);
        }
        if (installedCount == 0) {
            contentContainer.addView(makeText("Ninguno de los paquetes bloatware de la lista está instalado en este dispositivo (o falta visibilidad).", 11, COL_MUTED, false));
        }
    }

    private void renderShellAndMyths() {
        // Live Shell runner
        LinearLayout shCard = makeCard();
        shCard.addView(makeText("Consola Shell / Shizuku / Root", 14, COL_TEXT, true));
        shCard.addView(spacer(6));

        EditText cmdInput = new EditText(this);
        cmdInput.setHint("Ej: dumpsys battery | sm fstrim | dumpsys media.camera");
        cmdInput.setHintTextColor(COL_MUTED);
        cmdInput.setTextColor(COL_TEXT);
        cmdInput.setTypeface(Typeface.MONOSPACE);
        cmdInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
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
            .setPositiveButton("Copiar guía", (d, w) -> copyText("Guía LMC 8.4", TuningCatalog.verifiedGcamGuide()))
            .setNegativeButton("Cerrar", null)
            .show());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.rightMargin = dp(8);
        runRow.addView(execBtn, lp);
        runRow.addView(gcamBtn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        shCard.addView(runRow);
        shCard.addView(spacer(8));

        // Quick preset chips
        HorizontalScrollView phsv = new HorizontalScrollView(this);
        LinearLayout prows = new LinearLayout(this);
        String[][] presets = {
            {"Batería", "dumpsys battery | head -n 15"},
            {"Swaps", "cat /proc/swaps; free -m"},
            {"Display", "wm size; dumpsys display | grep fps= | head -n 5"},
            {"RAW Check", "dumpsys media.camera | grep -A1 availableCapabilities | head -n 16"},
            {"Thermal", "dumpsys thermalservice | head -n 20"}
        };
        for (String[] pr : presets) {
            TextView chip = makeText(pr[0], 11, COL_TEAL, true);
            chip.setBackground(roundBox(COL_TEAL_DIM, COL_BORDER, 1, 999));
            chip.setPadding(dp(10), dp(6), dp(10), dp(6));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            clp.rightMargin = dp(6);
            chip.setOnClickListener(v -> {
                cmdInput.setText(pr[1]);
                runScriptBatch(pr[0], pr[1]);
            });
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

        // Anti-placebo matrix
        LinearLayout mythTitle = makeCard();
        mythTitle.addView(makeText("Auditoría Anti-Placebo (Verdad vs. Mitos)", 15, COL_TEAL, true));
        mythTitle.addView(spacer(4));
        mythTitle.addView(makeText("Separación técnica honesta de lo que SÍ mejora el Moto G15 frente a consejos falsos o dañinos.", 12, COL_SUB, false));
        contentContainer.addView(mythTitle);

        for (TuningCatalog.MythEntry m : TuningCatalog.MYTHS) {
            LinearLayout card = makeCard();
            LinearLayout top = new LinearLayout(this);
            top.setOrientation(LinearLayout.HORIZONTAL);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(makeText(m.title, 13, COL_TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            int badgeCol = m.real ? COL_GREEN : (m.harmful ? COL_RED : COL_AMBER);
            top.addView(makeBadge(m.badge, badgeCol));
            card.addView(top);
            card.addView(spacer(4));
            card.addView(makeText(m.detail, 12, COL_SUB, false));
            contentContainer.addView(card);
        }
    }

    private void runScriptBatch(String label, String script) {
        consoleAppend("\n$ [" + label + "]\n");
        if (currentBackend == ShellExecutor.Backend.ADB_ONLY && !ShellExecutor.isShizukuWaitingPermission()) {
            String adb = toAdbCommandBlock(script);
            consoleAppend("Sin Shizuku/Root. Script ADB listo para copiar:\n" + adb + "\n");
            new AlertDialog.Builder(this)
                .setTitle("Sin Shizuku ni Root activo")
                .setMessage("Inicia Shizuku o copia estos comandos para ejecutarlos desde PC con ADB:\n\n" + adb)
                .setPositiveButton("Copiar ADB", (d, w) -> copyText(label, adb))
                .setNegativeButton("Cerrar", null)
                .show();
            return;
        }
        toast("Ejecutando: " + label + "...");
        executor.execute(() -> {
            ShellExecutor.Result res = ShellExecutor.exec(script);
            main.post(() -> {
                StringBuilder msg = new StringBuilder();
                msg.append("[").append(res.backend.label).append(" · exit=").append(res.exitCode)
                    .append(" · ").append(res.durationMs).append("ms]\n");
                if (!res.stdout.isEmpty()) msg.append(res.stdout).append("\n");
                if (!res.stderr.isEmpty()) msg.append("ERR: ").append(res.stderr).append("\n");
                consoleAppend(msg.toString());
                toast(res.ok() ? ("OK: " + label) : ("Revisar log (exit " + res.exitCode + ")"));
            });
        });
    }

    private void consoleAppend(String s) {
        consoleLog.append(s);
        if (consoleLog.length() > 14000) {
            consoleLog.delete(0, consoleLog.length() - 10000);
        }
        if (liveConsoleView != null) {
            liveConsoleView.setText(consoleLog.toString());
        }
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
            toast("Copiado al portapapeles: " + label);
        }
    }

    private List<String> mergeLists(List<String> a, List<String> b) {
        List<String> out = new ArrayList<>(a);
        for (String s : b) if (!out.contains(s)) out.add(s);
        Collections.sort(out);
        return out;
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    private LinearLayout makeCard() {
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackground(roundBox(COL_SURFACE, COL_BORDER, 1, 12));
        ll.setPadding(dp(14), dp(12), dp(14), dp(12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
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
        TextView tv = makeText(text, 10, color, true);
        tv.setBackground(roundBox(Color.argb(40, Color.red(color), Color.green(color), Color.blue(color)), color, 1, 999));
        tv.setPadding(dp(10), dp(4), dp(10), dp(4));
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
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        return b;
    }

    private Button makeSmallButton(String text, int bg, int fg) {
        Button b = makeButton(text, bg, fg);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        b.setPadding(dp(8), dp(7), dp(8), dp(7));
        b.setMinimumHeight(dp(36));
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
