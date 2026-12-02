package com.codepilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * AI provider configuration. Credentials come exclusively from environment variables.
 */
@ConfigurationProperties(prefix = "codepilot.ai")
public record AiProperties(
        String provider,
        String apiKey,
        String model,
        String effort,
        long maxOutputTokens,
        long timeoutSeconds,
        int maxRetries,
        int maxInputChars,
        boolean refusalFallback) {

    public boolean isConfigured() {
        return apiKey != null && !apiKey.isBlank();
    }
}
