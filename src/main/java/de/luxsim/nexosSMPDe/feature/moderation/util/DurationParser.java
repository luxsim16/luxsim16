package de.luxsim.nexosSMPDe.feature.moderation.util;

public final class DurationParser {

    private DurationParser() {
    }

    public static long parseToMillis(String input) {
        if (input == null || input.isBlank()) {
            return -1L;
        }

        String lower = input.trim().toLowerCase();
        if (lower.length() < 2) {
            return -1L;
        }

        char unit = lower.charAt(lower.length() - 1);
        String number = lower.substring(0, lower.length() - 1);

        long value;
        try {
            value = Long.parseLong(number);
        } catch (NumberFormatException ex) {
            return -1L;
        }

        return switch (unit) {
            case 's' -> value * 1000L;
            case 'm' -> value * 60_000L;
            case 'h' -> value * 3_600_000L;
            case 'd' -> value * 86_400_000L;
            case 'y' -> value * 31_536_000_000L;
            default -> -1L;
        };
    }
}
