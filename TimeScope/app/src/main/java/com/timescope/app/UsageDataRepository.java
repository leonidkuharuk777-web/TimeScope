package com.timescope.app;

import android.app.usage.UsageStats;
import android.app.AppOpsManager;
import android.os.Process;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class UsageDataRepository {
    private UsageDataRepository() {}

    public static boolean hasUsageAccess(Context context) {
        try {
            AppOpsManager appOps = (AppOpsManager) context.getSystemService(Context.APP_OPS_SERVICE);
            if (appOps == null) return false;
            int mode = appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(), context.getPackageName());
            return mode == AppOpsManager.MODE_ALLOWED;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static List<AppUsage> load(Context context, UsageRange range, boolean showSystem) {
        UsageStatsManager manager = (UsageStatsManager) context.getSystemService(Context.USAGE_STATS_SERVICE);
        if (manager == null) return Collections.emptyList();

        long end = System.currentTimeMillis();
        long start;
        int interval;
        switch (range) {
            case TODAY:
                start = startOfDay(end);
                interval = UsageStatsManager.INTERVAL_DAILY;
                break;
            case WEEK:
                start = end - 7L * 86400000L;
                interval = UsageStatsManager.INTERVAL_DAILY;
                break;
            case MONTH:
                start = end - 30L * 86400000L;
                interval = UsageStatsManager.INTERVAL_DAILY;
                break;
            case QUARTER:
                start = end - 90L * 86400000L;
                interval = UsageStatsManager.INTERVAL_DAILY;
                break;
            case YEAR:
                start = end - 366L * 86400000L;
                interval = UsageStatsManager.INTERVAL_MONTHLY;
                break;
            case ALL:
            default:
                start = 0L;
                interval = UsageStatsManager.INTERVAL_YEARLY;
                break;
        }

        List<UsageStats> stats;
        try {
            stats = manager.queryUsageStats(interval, start, end);
        } catch (RuntimeException e) {
            return Collections.emptyList();
        }
        if (stats == null || stats.isEmpty()) return Collections.emptyList();

        Map<String, Aggregate> totals = new HashMap<>();
        for (UsageStats item : stats) {
            if (item == null || item.getPackageName() == null) continue;
            String packageName = item.getPackageName();
            if (packageName.equals(context.getPackageName())) continue;
            Aggregate aggregate = totals.get(packageName);
            if (aggregate == null) aggregate = new Aggregate();
            aggregate.time += Math.max(0L, item.getTotalTimeInForeground());
            aggregate.last = Math.max(aggregate.last, item.getLastTimeUsed());
            totals.put(packageName, aggregate);
        }

        PackageManager pm = context.getPackageManager();
        List<AppUsage> result = new ArrayList<>();
        for (Map.Entry<String, Aggregate> entry : totals.entrySet()) {
            if (entry.getValue().time <= 0L) continue;
            String pkg = entry.getKey();
            try {
                ApplicationInfo info = pm.getApplicationInfo(pkg, 0);
                boolean system = (info.flags & ApplicationInfo.FLAG_SYSTEM) != 0;
                if (!showSystem && system) continue;
                String label = String.valueOf(pm.getApplicationLabel(info));
                Drawable icon = pm.getApplicationIcon(info);
                result.add(new AppUsage(pkg, label, icon, entry.getValue().time, entry.getValue().last, system));
            } catch (PackageManager.NameNotFoundException | SecurityException ignored) {
                // Package visibility can hide apps without launcher entries; preserve their package identifier.
                String label = pkg;
                result.add(new AppUsage(pkg, label, null, entry.getValue().time, entry.getValue().last, false));
            }
        }
        result.sort((a, b) -> Long.compare(b.foregroundMs, a.foregroundMs));
        return result;
    }

    public static AppUsage find(Context context, String packageName, UsageRange range) {
        for (AppUsage usage : load(context, range, true)) {
            if (usage.packageName.equals(packageName)) return usage;
        }
        return null;
    }

    private static long startOfDay(long millis) {
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTimeInMillis(millis);
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }

    private static final class Aggregate {
        long time;
        long last;
    }
}
