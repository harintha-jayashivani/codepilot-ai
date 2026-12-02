package com.codepilot.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codepilot.security.RateLimitFilter;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.Cookie;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Boots the full application against a real PostgreSQL (Testcontainers) with the AI provider stubbed.
 * The container is shared by all integration test classes.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTestBase.StubConfig.class)
public abstract class IntegrationTestBase {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    static {
        POSTGRES.start();
    }

    @TestConfiguration
    static class StubConfig {
        @Bean
        StubAiProvider stubAiProvider() {
            return new StubAiProvider();
        }
    }

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected StubAiProvider aiStub;

    @Autowired
    protected RateLimitFilter rateLimitFilter;

    @BeforeEach
    void resetStubs() {
        aiStub.reset();
        rateLimitFilter.reset();
    }

    /** Registers a fresh user and returns the session cookie. */
    protected Cookie registerUser() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@example.com";
        String body = """
                {"email":"%s","password":"Password1234","displayName":"Test User"}
                """.formatted(email);
        Cookie cookie = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getCookie("cp_token");
        if (cookie == null) {
            throw new IllegalStateException("No auth cookie returned");
        }
        return cookie;
    }
}
