package com.moto.g15apex;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Inspects installed launchable apps, games, editors, cameras, and bloatware packages.
 */
public final class AppInfoHelper {
    public static final class AppItem {
        public final String pkg;
        public final String label;
        public final boolean isGame;
        public final boolean isCreator;
        public final boolean isSystem;

        public AppItem(String pkg, String label, boolean isGame, boolean isCreator, boolean isSystem) {
            this.pkg = pkg;
            this.label = label;
            this.isGame = isGame;
            this.isCreator = isCreator;
            this.isSystem = isSystem;
        }
    }

    private AppInfoHelper() {}

    public static List<AppItem> listLaunchableApps(Context ctx) {
        PackageManager pm = ctx.getPackageManager();
        Set<String> seen = new HashSet<>();
        List<AppItem> items = new ArrayList<>();

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> resolved = pm.queryIntentActivities(intent, 0);

        for (ResolveInfo ri : resolved) {
            String pkg = ri.activityInfo.packageName;
            if (pkg.equals(ctx.getPackageName()) || !seen.add(pkg)) continue;
            ApplicationInfo ai = ri.activityInfo.applicationInfo;
            String label = String.valueOf(ri.loadLabel(pm));
            boolean isSys = (ai.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
            boolean isGame = (ai.category == ApplicationInfo.CATEGORY_GAME)
                || TuningCatalog.KNOWN_GAMES.contains(pkg);
            boolean isCreator = TuningCatalog.KNOWN_CREATORS.contains(pkg);
            items.add(new AppItem(pkg, label, isGame, isCreator, isSys));
        }

        Collections.sort(items, Comparator
            .<AppItem>comparingInt(a -> a.isGame ? 0 : (a.isCreator ? 1 : (a.isSystem ? 3 : 2)))
            .thenComparing(a -> a.label.toLowerCase()));
        return items;
    }

    public static boolean isPackageInstalled(Context ctx, String pkg) {
        try {
            ctx.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    public static List<String> getInstalledMatching(Context ctx, List<String> candidates) {
        List<String> out = new ArrayList<>();
        for (String pkg : candidates) {
            if (isPackageInstalled(ctx, pkg)) out.add(pkg);
        }
        return out;
    }
}
