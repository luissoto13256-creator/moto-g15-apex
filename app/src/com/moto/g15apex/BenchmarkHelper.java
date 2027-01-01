package com.moto.g15apex;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stores real Before/After measurements (am start -W TotalTime ms and available RAM).
 */
public final class BenchmarkHelper {
    private static final String PREFS = "g15_apex_bench";
    private static final Pattern TOTAL_TIME = Pattern.compile("TotalTime:\\s*(\\d+)");

    private BenchmarkHelper() {}

    public static int parseTotalTimeMs(String output) {
        if (output == null) return -1;
        Matcher m = TOTAL_TIME.matcher(output);
        if (m.find()) {
            try { return Integer.parseInt(m.group(1)); } catch (Throwable ignored) {}
        }
        return -1;
    }

    public static void saveBaseline(Context ctx, String pkg, int launchMs, long ramAvailMb) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        sp.edit()
            .putString("pkg", pkg)
            .putInt("launchMs", launchMs)
            .putLong("ramAvailMb", ramAvailMb)
            .apply();
    }

    public static String formatComparison(Context ctx, String pkg, int newMs, long newRamMb) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String basePkg = sp.getString("pkg", "");
        int baseMs = sp.getInt("launchMs", -1);
        long baseRam = sp.getLong("ramAvailMb", -1L);
        if (!pkg.equals(basePkg) || baseMs <= 0 || newMs <= 0) {
            return String.format(Locale.US, "Medición actual (%s): arranque %d ms | RAM libre %d MB",
                pkg, newMs, newRamMb);
        }
        int deltaMs = newMs - baseMs;
        int pct = Math.round(((float) deltaMs / baseMs) * 100f);
        long deltaRam = newRamMb - baseRam;
        return String.format(Locale.US,
            "Antes: %d ms -> Ahora: %d ms (%+d ms / %+d%%)\nRAM libre: %d MB -> %d MB (%+d MB)",
            baseMs, newMs, deltaMs, pct, baseRam, newRamMb, deltaRam);
    }

    public static String readBaselineSummary(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String pkg = sp.getString("pkg", "");
        int ms = sp.getInt("launchMs", -1);
        long ram = sp.getLong("ramAvailMb", -1L);
        if (pkg.isEmpty() || ms <= 0) return "Sin línea base guardada todavía.";
        return String.format(Locale.US, "Base guardada: %s · %d ms · %d MB libres", pkg, ms, ram);
    }
}
