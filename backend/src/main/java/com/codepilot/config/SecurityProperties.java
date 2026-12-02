package com.codepilot.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "codepilot.security")
public record SecurityProperties(
        String jwtSecret,
        long jwtTtlMinutes,
        String cookieName,
        boolean cookieSecure,
        String tokenEncryptionKey,
        List<String> corsAllowedOrigins) {
}
