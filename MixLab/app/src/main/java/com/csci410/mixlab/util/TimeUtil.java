package com.csci410.mixlab.util;

import java.util.Locale;

public final class TimeUtil {
    private TimeUtil() { }

    /** 222000 -> "3:42" */
    public static String format(long ms) {
        long totalSec = Math.max(0, ms) / 1000;
        return String.format(Locale.US, "%d:%02d", totalSec / 60, totalSec % 60);
    }
}
