package com.timescope.app;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class UsageFormat {
    private UsageFormat() {}

    public static String duration(long millis) {
        long minutes = Math.max(0L, millis) / 60000L;
        long days = minutes / 1440L;
        long hours = (minutes % 1440L) / 60L;
        long mins = minutes % 60L;
        if (days > 0) return days + " дн " + hours + " ч";
        if (hours > 0) return hours + " ч " + mins + " мин";
        return mins + " мин";
    }

    public static String durationShort(long millis) {
        long minutes = Math.max(0L, millis) / 60000L;
        long days = minutes / 1440L;
        long hours = (minutes % 1440L) / 60L;
        if (days > 0) return days + "д " + hours + "ч";
        if (hours > 0) return hours + "ч " + (minutes % 60L) + "м";
        return minutes + "м";
    }

    public static String dateTime(long millis) {
        if (millis <= 0L) return "Нет данных";
        long age = System.currentTimeMillis() - millis;
        if (age >= 0 && age < 24L * 60L * 60L * 1000L) {
            return "Сегодня, " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
        }
        if (age >= 24L * 60L * 60L * 1000L && age < 48L * 60L * 60L * 1000L) {
            return "Вчера, " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(millis));
        }
        return new SimpleDateFormat("d MMM yyyy, HH:mm", Locale.forLanguageTag("ru")).format(new Date(millis));
    }

    public static String percent(long value, long total) {
        if (total <= 0L) return "0%";
        return Math.round((double) value * 100.0 / (double) total) + "%";
    }
}
