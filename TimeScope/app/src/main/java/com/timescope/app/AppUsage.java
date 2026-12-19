package com.timescope.app;

import android.graphics.drawable.Drawable;

public final class AppUsage {
    public final String packageName;
    public final String name;
    public final Drawable icon;
    public final long foregroundMs;
    public final long lastUsed;
    public final boolean systemApp;

    public AppUsage(String packageName, String name, Drawable icon, long foregroundMs, long lastUsed, boolean systemApp) {
        this.packageName = packageName;
        this.name = name;
        this.icon = icon;
        this.foregroundMs = Math.max(0L, foregroundMs);
        this.lastUsed = Math.max(0L, lastUsed);
        this.systemApp = systemApp;
    }
}
