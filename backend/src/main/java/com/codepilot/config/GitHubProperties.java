package com.codepilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codepilot.github")
public record GitHubProperties(
        String clientId,
        String clientSecret,
        String redirectUri,
        String frontendUrl,
        String apiBaseUrl,
        String oauthBaseUrl,
        int maxFilesPerAnalysis,
        int maxFileBytes) {

    public boolean isOAuthConfigured() {
        return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
    }
}
