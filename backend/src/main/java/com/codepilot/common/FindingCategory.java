package com.codepilot.common;

import java.util.Locale;

public enum FindingCategory {
    BUG,
    SECURITY,
    PERFORMANCE,
    READABILITY,
    MAINTAINABILITY,
    DUPLICATION,
    BEST_PRACTICE,
    ERROR_HANDLING,
    RESOURCE_MANAGEMENT,
    NULL_SAFETY,
    LOGIC,
    INPUT_VALIDATION;

    public static FindingCategory parseLenient(String value) {
        if (value == null) {
            return BEST_PRACTICE;
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            return BEST_PRACTICE;
        }
    }
}
