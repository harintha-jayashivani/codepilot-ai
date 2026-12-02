package com.codepilot.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codepilot.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int requestsPerMinute,
        int aiRequestsPerMinute,
        int authRequestsPerMinute) {
}
