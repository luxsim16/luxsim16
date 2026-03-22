package de.luxsim.nexosSMPDe.feature.keyall;

public final class KeyallState {

    private static volatile long nextRunAt = -1L;
    private static volatile int intervalMinutes = 45;

    private KeyallState() {
    }

    public static void update(long nextRunAtMillis, int interval) {
        nextRunAt = nextRunAtMillis;
        intervalMinutes = interval;
    }

    public static long secondsUntilNextRun() {
        if (nextRunAt <= 0L) {
            return Math.max(60L, intervalMinutes * 60L);
        }
        return Math.max(0L, (nextRunAt - System.currentTimeMillis()) / 1000L);
    }

    public static String formattedRemaining() {
        long total = secondsUntilNextRun();
        long hours = total / 3600L;
        long minutes = (total % 3600L) / 60L;
        long seconds = total % 60L;

        if (hours > 0) {
            return hours + "h " + minutes + "m";
        }
        if (minutes > 0) {
            return minutes + "m " + seconds + "s";
        }
        return seconds + "s";
    }

    public static int getIntervalMinutes() {
        return intervalMinutes;
    }
}
