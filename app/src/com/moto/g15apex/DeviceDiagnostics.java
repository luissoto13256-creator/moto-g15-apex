package com.moto.g15apex;

import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.ImageFormat;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.util.Range;
import android.util.Size;
import android.view.Display;
import android.view.WindowManager;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Collects genuine, live hardware telemetry and Camera2 API capability inspection.
 */
public final class DeviceDiagnostics {
    public static final class CameraReport {
        public final String id;
        public final String facing;
        public final String hwLevel;
        public final boolean hasRaw;
        public final boolean hasManualSensor;
        public final String maxJpeg;
        public final String maxRaw;
        public final String fpsRanges;

        public CameraReport(String id, String facing, String hwLevel, boolean hasRaw,
                            boolean hasManualSensor, String maxJpeg, String maxRaw, String fpsRanges) {
            this.id = id;
            this.facing = facing;
            this.hwLevel = hwLevel;
            this.hasRaw = hasRaw;
            this.hasManualSensor = hasManualSensor;
            this.maxJpeg = maxJpeg;
            this.maxRaw = maxRaw;
            this.fpsRanges = fpsRanges;
        }
    }

    public static final class Snapshot {
        public String model;
        public String device;
        public String brand;
        public String hardware;
        public String board;
        public String androidRelease;
        public int sdkInt;
        public String buildDisplay;
        public String abis;
        public int cpuCores;
        public boolean isMotoG15;

        public long ramTotalMb;
        public long ramAvailMb;
        public long swapTotalMb;
        public long swapFreeMb;
        public boolean possibleRamBoost;

        public long storageTotalGb;
        public long storageFreeGb;

        public int batteryPct;
        public float batteryTempC;
        public int batteryVoltageMv;
        public String batteryStatus;

        public int screenW;
        public int screenH;
        public float activeHz;
        public String supportedHz;

        public boolean anyCameraRaw;
        public final List<CameraReport> cameras = new ArrayList<>();
    }

    private DeviceDiagnostics() {}

    @SuppressWarnings("deprecation")
    public static Snapshot collect(Context ctx) {
        Snapshot s = new Snapshot();
        s.model = Build.MODEL;
        s.device = Build.DEVICE;
        s.brand = Build.BRAND;
        s.hardware = Build.HARDWARE;
        s.board = Build.BOARD;
        s.androidRelease = Build.VERSION.RELEASE;
        s.sdkInt = Build.VERSION.SDK_INT;
        s.buildDisplay = Build.DISPLAY;
        s.abis = Arrays.toString(Build.SUPPORTED_ABIS);
        s.cpuCores = Runtime.getRuntime().availableProcessors();

        String devLower = (s.device == null ? "" : s.device.toLowerCase(Locale.US));
        String modLower = (s.model == null ? "" : s.model.toLowerCase(Locale.US));
        s.isMotoG15 = devLower.startsWith("lamu") || modLower.contains("g15");

        // RAM via ActivityManager + Swap via /proc/meminfo
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            s.ramTotalMb = mi.totalMem / (1024L * 1024L);
            s.ramAvailMb = mi.availMem / (1024L * 1024L);
        } catch (Throwable ignored) {}

        parseMeminfo(s);
        // On 4GB Moto G15, standard zram is typically ~2GB; >= 3.0GB swap or /data swapfile hints RAM Boost
        s.possibleRamBoost = s.swapTotalMb > 2800 || hasStorageSwap();

        // Storage
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            s.storageTotalGb = stat.getTotalBytes() / (1024L * 1024L * 1024L);
            s.storageFreeGb = stat.getAvailableBytes() / (1024L * 1024L * 1024L);
        } catch (Throwable ignored) {}

        // Battery
        try {
            Intent bi = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (bi != null) {
                int level = bi.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                int scale = bi.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                s.batteryPct = scale > 0 ? (level * 100) / scale : level;
                s.batteryTempC = bi.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) / 10f;
                s.batteryVoltageMv = bi.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0);
                int st = bi.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                s.batteryStatus = (st == BatteryManager.BATTERY_STATUS_CHARGING) ? "Cargando"
                    : (st == BatteryManager.BATTERY_STATUS_FULL) ? "Completa" : "Descargando";
            }
        } catch (Throwable ignored) {}

        // Display modes & hardware Hz
        try {
            Display display = null;
            if (Build.VERSION.SDK_INT >= 30) {
                display = ctx.getDisplay();
            } else {
                WindowManager wm = (WindowManager) ctx.getSystemService(Context.WINDOW_SERVICE);
                if (wm != null) display = wm.getDefaultDisplay();
            }
            if (display != null) {
                Display.Mode active = display.getMode();
                s.screenW = active.getPhysicalWidth();
                s.screenH = active.getPhysicalHeight();
                s.activeHz = active.getRefreshRate();
                StringBuilder hz = new StringBuilder();
                for (Display.Mode m : display.getSupportedModes()) {
                    String tag = String.format(Locale.US, "%.0fHz", m.getRefreshRate());
                    if (hz.indexOf(tag) < 0) {
                        if (hz.length() > 0) hz.append(", ");
                        hz.append(tag);
                    }
                }
                s.supportedHz = hz.toString();
            }
        } catch (Throwable ignored) {}

        // Camera2 API live probe
        probeCameras(ctx, s);
        return s;
    }

    private static void parseMeminfo(Snapshot s) {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("SwapTotal:")) {
                    s.swapTotalMb = parseKbLine(line) / 1024L;
                } else if (line.startsWith("SwapFree:")) {
                    s.swapFreeMb = parseKbLine(line) / 1024L;
                }
            }
        } catch (Throwable ignored) {}
    }

    private static boolean hasStorageSwap() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/swaps"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.contains("/data/") || line.contains("swapfile") || line.contains("loop")) {
                    return true;
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static long parseKbLine(String line) {
        String digits = line.replaceAll("[^0-9]", "");
        return digits.isEmpty() ? 0L : Long.parseLong(digits);
    }

    private static void probeCameras(Context ctx, Snapshot s) {
        try {
            CameraManager cm = (CameraManager) ctx.getSystemService(Context.CAMERA_SERVICE);
            if (cm == null) return;
            for (String id : cm.getCameraIdList()) {
                CameraCharacteristics cc = cm.getCameraCharacteristics(id);
                Integer facingInt = cc.get(CameraCharacteristics.LENS_FACING);
                String facing = (facingInt != null && facingInt == CameraCharacteristics.LENS_FACING_FRONT)
                    ? "Frontal" : (facingInt != null && facingInt == CameraCharacteristics.LENS_FACING_BACK)
                    ? "Trasera" : "Otra";

                Integer lvl = cc.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL);
                String hwLevel = hwLevelName(lvl == null ? -1 : lvl);

                int[] caps = cc.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES);
                boolean hasRaw = false;
                boolean hasManual = false;
                if (caps != null) {
                    for (int c : caps) {
                        if (c == CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW) hasRaw = true;
                        if (c == CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) hasManual = true;
                    }
                }
                if (hasRaw) s.anyCameraRaw = true;

                String maxJpeg = "N/A";
                String maxRaw = "No expuesto";
                StreamConfigurationMap map = cc.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                if (map != null) {
                    Size j = largestSize(map.getOutputSizes(ImageFormat.JPEG));
                    if (j != null) maxJpeg = j.getWidth() + "x" + j.getHeight();
                    Size r = largestSize(map.getOutputSizes(ImageFormat.RAW_SENSOR));
                    if (r != null) maxRaw = r.getWidth() + "x" + r.getHeight();
                }

                Range<Integer>[] fps = cc.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES);
                StringBuilder fpsStr = new StringBuilder();
                if (fps != null) {
                    for (Range<Integer> r : fps) {
                        if (fpsStr.length() > 0) fpsStr.append(" ");
                        fpsStr.append("[").append(r.getLower()).append("-").append(r.getUpper()).append("]");
                    }
                }
                s.cameras.add(new CameraReport(id, facing, hwLevel, hasRaw, hasManual,
                    maxJpeg, maxRaw, fpsStr.toString()));
            }
        } catch (Throwable ignored) {}
    }

    private static Size largestSize(Size[] sizes) {
        if (sizes == null || sizes.length == 0) return null;
        Size best = sizes[0];
        long bestArea = (long) best.getWidth() * best.getHeight();
        for (Size sz : sizes) {
            long area = (long) sz.getWidth() * sz.getHeight();
            if (area > bestArea) {
                best = sz;
                bestArea = area;
            }
        }
        return best;
    }

    private static String hwLevelName(int lvl) {
        switch (lvl) {
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY: return "LEGACY";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED: return "LIMITED";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL: return "FULL";
            case CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3: return "LEVEL_3";
            default: return "DESCONOCIDO";
        }
    }
}
