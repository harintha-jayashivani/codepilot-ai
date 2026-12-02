package com.codepilot.security;

import com.codepilot.config.RateLimitProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * In-memory token-bucket rate limiter keyed by user id (or client IP when anonymous).
 * Three buckets: authentication endpoints, AI-backed endpoints, and general API traffic.
 * Suitable for a single instance; a distributed deployment should back this with Redis.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitProperties properties;
    private final Clock clock;
    private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(RateLimitProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !properties.enabled() || !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        String tier;
        int limit;
        if (uri.startsWith("/api/auth/login") || uri.startsWith("/api/auth/register")) {
            tier = "auth";
            limit = properties.authRequestsPerMinute();
        } else if (isAiEndpoint(request)) {
            tier = "ai";
            limit = properties.aiRequestsPerMinute();
        } else {
            tier = "api";
            limit = properties.requestsPerMinute();
        }
        String key = tier + ":" + clientKey(request);
        TokenBucket bucket = buckets.computeIfAbsent(key, k -> new TokenBucket(limit, clock.millis()));
        if (!bucket.tryConsume(clock.millis())) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setHeader("Retry-After", "60");
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("{\"title\":\"Too Many Requests\",\"status\":429,"
                    + "\"code\":\"RATE_LIMITED\",\"detail\":\"Rate limit exceeded. Please retry later.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean isAiEndpoint(HttpServletRequest request) {
        if (!"POST".equals(request.getMethod())) {
            return false;
        }
        String uri = request.getRequestURI();
        return uri.startsWith("/api/analyses/") || uri.matches("/api/github/repos/.+/analy[sz]e.*");
    }

    private static String clientKey(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return "u" + user.id();
        }
        return "ip" + request.getRemoteAddr();
    }

    /** Resets all buckets. Intended for tests. */
    public void reset() {
        buckets.clear();
    }

    static final class TokenBucket {
        private final int capacity;
        private final double refillPerMilli;
        private double tokens;
        private long lastRefill;

        TokenBucket(int capacityPerMinute, long now) {
            this.capacity = capacityPerMinute;
            this.refillPerMilli = capacityPerMinute / 60_000.0;
            this.tokens = capacityPerMinute;
            this.lastRefill = now;
        }

        synchronized boolean tryConsume(long now) {
            tokens = Math.min(capacity, tokens + (now - lastRefill) * refillPerMilli);
            lastRefill = now;
            if (tokens >= 1) {
                tokens -= 1;
                return true;
            }
            return false;
        }
    }
}
