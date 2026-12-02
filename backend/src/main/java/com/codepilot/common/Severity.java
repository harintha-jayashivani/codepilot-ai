package com.codepilot.common;

import java.util.Locale;

public enum Severity {
    CRITICAL, HIGH, MEDIUM, LOW, INFO;

    /** Lenient parsing for AI output; unknown values degrade to INFO rather than failing. */
    public static Severity parseLenient(String value) {
        if (value == null) {
            return INFO;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return switch (value.trim().toLowerCase(Locale.ROOT)) {
                case "blocker", "severe" -> CRITICAL;
                case "major", "error" -> HIGH;
                case "minor", "warning", "warn" -> MEDIUM;
                case "trivial", "style" -> LOW;
                default -> INFO;
            };
        }
    }
}
