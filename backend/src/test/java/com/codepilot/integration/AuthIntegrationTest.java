package com.codepilot.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class AuthIntegrationTest extends IntegrationTestBase {

    private static final String REGISTER = """
            {"email":"%s","password":"Password1234","displayName":"Jane"}
            """;

    @Test
    void registerSetsHttpOnlyCookieAndAllowsAccessToProfile() throws Exception {
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content(REGISTER.formatted("Jane.Doe@Example.com")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("jane.doe@example.com"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();
        String setCookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("HttpOnly").contains("SameSite=Lax");
        Cookie cookie = result.getResponse().getCookie("cp_token");

        mvc.perform(get("/api/users/me").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("Jane"));
    }

    @Test
    void duplicateEmailIsRejected() throws Exception {
        String body = REGISTER.formatted("dup@example.com");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CONFLICT"));
    }

    @Test
    void validationErrorsAreReportedPerField() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"displayName\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.displayName").exists());
    }

    @Test
    void loginWithWrongPasswordFailsGenerically() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content(REGISTER.formatted("login@example.com"))).andExpect(status().isCreated());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"login@example.com\",\"password\":\"WrongPassword1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"WrongPassword1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"LOGIN@example.com\",\"password\":\"Password1234\"}"))
                .andExpect(status().isOk())
                .andExpect(header().exists("Set-Cookie"));
    }

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/analyses")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/me").cookie(new Cookie("cp_token", "garbage"))).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutClearsCookie() throws Exception {
        String setCookie = mvc.perform(post("/api/auth/logout")).andExpect(status().isNoContent())
                .andReturn().getResponse().getHeader("Set-Cookie");
        assertThat(setCookie).contains("cp_token=").contains("Max-Age=0");
    }

    @Test
    void profileSettingsAndPasswordCanBeManaged() throws Exception {
        Cookie cookie = registerUser();
        mvc.perform(put("/api/users/me").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"Renamed\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.displayName").value("Renamed"));

        mvc.perform(get("/api/users/me/settings").cookie(cookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.theme").value("DARK"));
        mvc.perform(put("/api/users/me/settings").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"theme\":\"LIGHT\",\"defaultLanguage\":\"PYTHON\",\"storeSourceCode\":false,\"testFrameworkJs\":\"JEST\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.storeSourceCode").value(false));

        mvc.perform(put("/api/users/me/password").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"wrong\",\"newPassword\":\"NewPassword123\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/users/me/password").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"Password1234\",\"newPassword\":\"NewPassword123\"}"))
                .andExpect(status().isNoContent());

        mvc.perform(delete("/api/users/me").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"NewPassword123\"}"))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/users/me").cookie(cookie)).andExpect(status().isNotFound());
    }
}
