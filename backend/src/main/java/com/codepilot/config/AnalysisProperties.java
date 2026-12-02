package com.codepilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codepilot.analysis")
public record AnalysisProperties(
        int maxSourceChars,
        int toolTimeoutSeconds,
        boolean ruffEnabled,
        boolean banditEnabled,
        boolean semgrepEnabled,
        String semgrepConfig) {
}
