package com.virtualrun.platform.submission;

import java.math.BigDecimal;

/**
 * Shared formatting helpers for duration (HH:MM:SS) and average pace (m:ss /km).
 */
public final class RunFormatUtil {

    private RunFormatUtil() {
    }

    public static String formatDuration(long totalSeconds) {
        long safe = Math.max(0L, totalSeconds);
        long hours = safe / 3600;
        long minutes = (safe % 3600) / 60;
        long seconds = safe % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    public static String formatPace(BigDecimal distanceKm, long durationSeconds) {
        if (distanceKm == null || distanceKm.doubleValue() <= 0.0 || durationSeconds <= 0) {
            return "—";
        }
        long secPerKm = Math.round(durationSeconds / distanceKm.doubleValue());
        long minutes = secPerKm / 60;
        long seconds = secPerKm % 60;
        return String.format("%d:%02d /km", minutes, seconds);
    }
}
