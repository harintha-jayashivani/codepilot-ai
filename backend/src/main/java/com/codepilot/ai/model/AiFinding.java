package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AiFinding(
        @JsonPropertyDescription("Short title of the issue, max 120 characters") String title,
        @JsonPropertyDescription("What the problem is") String description,
        @JsonPropertyDescription("One of CRITICAL, HIGH, MEDIUM, LOW, INFO") String severity,
        @JsonPropertyDescription("One of BUG, SECURITY, PERFORMANCE, READABILITY, MAINTAINABILITY, DUPLICATION, "
                + "BEST_PRACTICE, ERROR_HANDLING, RESOURCE_MANAGEMENT, NULL_SAFETY, LOGIC, INPUT_VALIDATION") String category,
        @JsonPropertyDescription("File path the issue is in, or empty string if a single snippet") String fileName,
        @JsonPropertyDescription("First line number (1-based) of the issue, or 0 if not applicable") int lineStart,
        @JsonPropertyDescription("Last line number (1-based) of the issue, or 0 if not applicable") int lineEnd,
        @JsonPropertyDescription("Why this matters and when it would manifest") String explanation,
        @JsonPropertyDescription("Concrete recommended fix") String recommendation,
        @JsonPropertyDescription("Improved replacement code, or empty string if not applicable") String suggestedCode) {
}
