package com.codepilot.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codepilot.config.SecurityProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[48]);

    private static SecurityProperties props(String secret) {
        return new SecurityProperties(secret, 60, "cp_token", false, null, List.of());
    }

    @Test
    void issuesAndParsesAccessToken() {
        JwtService service = new JwtService(props(SECRET), Clock.systemUTC());
        String token = service.issueAccessToken(new AuthenticatedUser(7L, "a@b.c", "USER"));
        assertThat(service.parseAccessToken(token)).hasValueSatisfying(u -> {
            assertThat(u.id()).isEqualTo(7L);
            assertThat(u.email()).isEqualTo("a@b.c");
        });
    }

    @Test
    void rejectsExpiredTamperedAndWrongAudienceTokens() {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        JwtService issuer = new JwtService(props(SECRET), Clock.fixed(now, ZoneOffset.UTC));
        String token = issuer.issueAccessToken(new AuthenticatedUser(1L, "a@b.c", "USER"));

        JwtService later = new JwtService(props(SECRET), Clock.fixed(now.plus(Duration.ofHours(2)), ZoneOffset.UTC));
        assertThat(later.parseAccessToken(token)).isEmpty();

        assertThat(issuer.parseAccessToken(token.substring(0, token.length() - 2) + "xx")).isEmpty();

        String state = issuer.issueOAuthState(1L, false);
        assertThat(issuer.parseAccessToken(state)).isEmpty();
        assertThat(issuer.parseOAuthState(state)).contains(1L);
        assertThat(issuer.parseOAuthState(token)).isEmpty();
    }

    @Test
    void requiresStrongSecret() {
        assertThatThrownBy(() -> new JwtService(props(""), Clock.systemUTC())).isInstanceOf(IllegalStateException.class);
        String weak = Base64.getEncoder().encodeToString(new byte[8]);
        assertThatThrownBy(() -> new JwtService(props(weak), Clock.systemUTC())).isInstanceOf(IllegalStateException.class);
    }
}
