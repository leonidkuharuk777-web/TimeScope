package com.timescope.app;

public enum UsageRange {
    TODAY("Сегодня"), WEEK("7 дней"), MONTH("30 дней"), QUARTER("90 дней"), YEAR("Год"), ALL("Всё время");

    public final String label;
    UsageRange(String label) { this.label = label; }
}
