package com.timescope.app;

public final class UsageFormatSmokeTest {
    public static void main(String[] args) {
        assertEquals("1 дн 9 ч", UsageFormat.duration(33L * 60L * 60L * 1000L));
        assertEquals("61 дн 11 ч", UsageFormat.duration(1475L * 60L * 60L * 1000L));
        assertEquals("0 мин", UsageFormat.duration(0L));
        assertEquals("50%", UsageFormat.percent(50L, 100L));
        assertEquals("0%", UsageFormat.percent(50L, 0L));
        System.out.println("UsageFormat smoke tests passed (5 assertions).");
    }
    private static void assertEquals(String expected, String actual) {
        if (!expected.equals(actual)) throw new AssertionError("Expected: " + expected + ", got: " + actual);
    }
}
