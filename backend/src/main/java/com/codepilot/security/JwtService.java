package com.codepilot.security;

import com.codepilot.config.SecurityProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/**
 * Issues and verifies HS256 JWTs. Also signs short-lived OAuth "state" tokens.
 */
@Service
public class JwtService {

    private static final String ISSUER = "codepilot";
    private static final String AUDIENCE_API = "codepilot-api";
    private static final String AUDIENCE_OAUTH_STATE = "codepilot-oauth-state";

    private final SecretKey key;
    private final Duration ttl;
    private final Clock clock;

    public JwtService(SecurityProperties properties, Clock clock) {
        String secret = properties.jwtSecret();
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("JWT_SECRET must be configured (base64, >= 32 bytes)");
        }
        byte[] bytes = Decoders.BASE64.decode(secret);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET must decode to at least 32 bytes");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
        this.ttl = Duration.ofMinutes(properties.jwtTtlMinutes());
        this.clock = clock;
    }

    public Duration ttl() {
        return ttl;
    }

    public String issueAccessToken(AuthenticatedUser user) {
        Instant now = clock.instant();
        return Jwts.builder()
                .issuer(ISSUER)
                .audience().add(AUDIENCE_API).and()
                .subject(String.valueOf(user.id()))
                .claims(Map.of("email", user.email(), "role", user.role()))
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(ttl)))
                .signWith(key)
                .compact();
    }

    public Optional<AuthenticatedUser> parseAccessToken(String token) {
        return parse(token, AUDIENCE_API).map(claims -> new AuthenticatedUser(
                Long.valueOf(claims.getSubject()),
                claims.get("email", String.class),
                claims.get("role", String.class)));
    }

    public String issueOAuthState(Long userId, boolean privateAccess) {
        Instant now = clock.instant();
        return Jwts.builder()
                .issuer(ISSUER)
                .audience().add(AUDIENCE_OAUTH_STATE).and()
                .subject(String.valueOf(userId))
                .claim("private", privateAccess)
                .id(UUID.randomUUID().toString())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(Duration.ofMinutes(10))))
                .signWith(key)
                .compact();
    }

    public Optional<Long> parseOAuthState(String state) {
        return parse(state, AUDIENCE_OAUTH_STATE).map(claims -> Long.valueOf(claims.getSubject()));
    }

    private Optional<Claims> parse(String token, String audience) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(key)
                    .requireIssuer(ISSUER)
                    .requireAudience(audience)
                    .clock(() -> Date.from(clock.instant()))
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
