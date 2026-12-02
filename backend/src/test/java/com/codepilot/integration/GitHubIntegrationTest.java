package com.codepilot.integration;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.codepilot.ai.model.AiRepositorySummary;
import com.codepilot.github.GitHubClient;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.servlet.http.Cookie;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class GitHubIntegrationTest extends IntegrationTestBase {

    @MockitoBean
    private GitHubClient gitHub;

    @BeforeEach
    void stubGitHub() {
        when(gitHub.getRepo(isNull(), eq("octo"), eq("demo"))).thenReturn(new GitHubClient.RepoInfo(
                99L, "octo/demo", "Demo repo", "main", "Python", false, "https://github.com/octo/demo", 5, null));
        when(gitHub.getTree(isNull(), eq("octo/demo"), eq("main"))).thenReturn(new GitHubClient.Tree(List.of(
                new GitHubClient.TreeEntry("src", "tree", 0),
                new GitHubClient.TreeEntry("src/app.py", "blob", 120),
                new GitHubClient.TreeEntry("README.md", "blob", 50),
                new GitHubClient.TreeEntry(".env", "blob", 30),
                new GitHubClient.TreeEntry("node_modules/x/index.js", "blob", 10)), false));
        when(gitHub.getFileContent(isNull(), eq("octo/demo"), eq("src/app.py"), eq("main")))
                .thenReturn("import subprocess\n\ndef run(cmd):\n    subprocess.run(cmd, shell=True)\n");
        when(gitHub.authorizeUrl(anyString(), anyString())).thenAnswer(inv ->
                "https://github.com/login/oauth/authorize?scope=" + inv.getArgument(1) + "&state=" + inv.getArgument(0));
    }

    private long addRepo(Cookie cookie) throws Exception {
        String body = mvc.perform(post("/api/github/repos").cookie(cookie).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"octo/demo\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("octo/demo"))
                .andReturn().getResponse().getContentAsString();
        return json.readTree(body).get("id").asLong();
    }

    @Test
    void publicRepositoryCanBeSelectedAndItsTreeHidesSensitiveFiles() throws Exception {
        Cookie cookie = registerUser();
        long id = addRepo(cookie);
        mvc.perform(get("/api/github/repos/" + id + "/tree").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries[*].path").value(hasItem("src/app.py")))
                .andExpect(jsonPath("$.entries[*].path").value(not(hasItem(".env"))))
                .andExpect(jsonPath("$.entries[*].path").value(not(hasItem("node_modules/x/index.js"))))
                .andExpect(jsonPath("$.hiddenSensitiveCount").value(1));
    }

    @Test
    void analysesSelectedFilesWithoutStoringContents() throws Exception {
        aiStub.respondWith(type -> new AiRepositorySummary("A tiny command runner.", "Single module",
                List.of("Python"), List.of("Small"), List.of("Command injection"), List.of()));
        Cookie cookie = registerUser();
        long id = addRepo(cookie);

        String body = mvc.perform(post("/api/github/repos/" + id + "/analyze").cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paths\":[\"src/app.py\"]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("REPOSITORY"))
                .andExpect(jsonPath("$.language").value("PYTHON"))
                .andExpect(jsonPath("$.sourceCode").doesNotExist())
                .andExpect(jsonPath("$.findings[*].ruleId").value(hasItem("CP-PY-006")))
                .andExpect(jsonPath("$.findings[0].fileName").value("src/app.py"))
                .andExpect(jsonPath("$.result.risks[0]").value("Command injection"))
                .andReturn().getResponse().getContentAsString();
        JsonNode node = json.readTree(body);
        mvc.perform(get("/api/github/repos").cookie(cookie))
                .andExpect(jsonPath("$[0].analysisCount").value(1))
                .andExpect(jsonPath("$[0].lastAnalyzedAt").exists());
        mvc.perform(get("/api/analyses").param("repositoryId", String.valueOf(id)).cookie(cookie))
                .andExpect(jsonPath("$.content[0].id").value(node.get("id").asLong()));
    }

    @Test
    void refusesSensitiveOrTraversalPaths() throws Exception {
        Cookie cookie = registerUser();
        long id = addRepo(cookie);
        mvc.perform(post("/api/github/repos/" + id + "/analyze").cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paths\":[\".env\"]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(containsString("secrets")));
        mvc.perform(post("/api/github/repos/" + id + "/analyze").cookie(cookie)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"paths\":[\"../../etc/passwd\"]}"))
                .andExpect(status().isBadRequest());
        verify(gitHub, never()).getFileContent(any(), any(), eq(".env"), any());
    }

    @Test
    void repositoriesAreOwnerScoped() throws Exception {
        Cookie alice = registerUser();
        Cookie bob = registerUser();
        long id = addRepo(alice);
        mvc.perform(get("/api/github/repos/" + id + "/tree").cookie(bob)).andExpect(status().isNotFound());
        mvc.perform(get("/api/github/repos").cookie(bob)).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void oauthFlowUsesLeastPrivilegeAndRejectsForgedState() throws Exception {
        Cookie cookie = registerUser();
        mvc.perform(post("/api/github/oauth/authorize").cookie(cookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value(containsString("scope=read:user&")));
        mvc.perform(post("/api/github/oauth/authorize").param("privateAccess", "true").cookie(cookie))
                .andExpect(jsonPath("$.url").value(containsString("scope=read:user repo")));

        mvc.perform(get("/api/github/oauth/callback").param("code", "abc").param("state", "forged"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", containsString("error=invalid_state")));
        verify(gitHub, never()).exchangeCode(anyString());

        mvc.perform(get("/api/github/status").cookie(cookie))
                .andExpect(jsonPath("$.connected").value(false))
                .andExpect(jsonPath("$.oauthConfigured").value(true));
    }
}
