package com.codepilot.github;

import com.codepilot.config.GitHubProperties;
import com.codepilot.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * Minimal GitHub REST/OAuth client. Tokens are passed in per call and never logged.
 */
@Component
public class GitHubClient {

    private final GitHubProperties properties;
    private final RestClient api;
    private final RestClient oauth;

    public GitHubClient(GitHubProperties properties, RestClient.Builder builder) {
        this.properties = properties;
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.api = builder.clone()
                .baseUrl(properties.apiBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader("X-GitHub-Api-Version", "2022-11-28")
                .defaultHeader(HttpHeaders.USER_AGENT, "CodePilot-AI")
                .build();
        this.oauth = builder.clone()
                .baseUrl(properties.oauthBaseUrl())
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.USER_AGENT, "CodePilot-AI")
                .build();
    }

    public record TokenResult(String accessToken, String scope) { }

    public record GitHubUser(String id, String login, String avatarUrl) { }

    public record RepoInfo(long id, String fullName, String description, String defaultBranch, String language,
                           boolean isPrivate, String htmlUrl, int stars, String updatedAt) { }

    public record TreeEntry(String path, String type, long size) { }

    public record Tree(List<TreeEntry> entries, boolean truncated) { }

    public String authorizeUrl(String state, String scope) {
        return UriComponentsBuilder.fromUriString(properties.oauthBaseUrl() + "/login/oauth/authorize")
                .queryParam("client_id", properties.clientId())
                .queryParam("redirect_uri", properties.redirectUri())
                .queryParam("scope", scope)
                .queryParam("state", state)
                .queryParam("allow_signup", "false")
                .encode()
                .build()
                .toUriString();
    }

    public TokenResult exchangeCode(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        form.add("code", code);
        form.add("redirect_uri", properties.redirectUri());
        JsonNode body = call(() -> oauth.post().uri("/login/oauth/access_token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class));
        if (body == null || !body.hasNonNull("access_token")) {
            throw ApiException.badRequest("GitHub did not return an access token");
        }
        return new TokenResult(body.get("access_token").asText(), body.path("scope").asText(""));
    }

    public GitHubUser currentUser(String token) {
        JsonNode n = call(() -> api.get().uri("/user").headers(h -> auth(h, token)).retrieve().body(JsonNode.class));
        return new GitHubUser(n.path("id").asText(), n.path("login").asText(), n.path("avatar_url").asText(null));
    }

    public List<RepoInfo> listUserRepos(String token, int page) {
        JsonNode n = call(() -> api.get()
                .uri(u -> u.path("/user/repos").queryParam("per_page", 50).queryParam("page", page)
                        .queryParam("sort", "updated").queryParam("affiliation", "owner,collaborator,organization_member")
                        .build())
                .headers(h -> auth(h, token)).retrieve().body(JsonNode.class));
        List<RepoInfo> repos = new ArrayList<>();
        if (n != null) {
            n.forEach(r -> repos.add(repo(r)));
        }
        return repos;
    }

    public RepoInfo getRepo(String token, String owner, String name) {
        JsonNode n = call(() -> api.get().uri("/repos/{owner}/{name}", owner, name)
                .headers(h -> auth(h, token)).retrieve().body(JsonNode.class));
        return repo(n);
    }

    public Tree getTree(String token, String fullName, String branch) {
        String[] parts = fullName.split("/", 2);
        JsonNode n = call(() -> api.get()
                .uri(u -> u.path("/repos/{owner}/{name}/git/trees/{branch}").queryParam("recursive", "1")
                        .build(parts[0], parts[1], branch))
                .headers(h -> auth(h, token)).retrieve().body(JsonNode.class));
        List<TreeEntry> entries = new ArrayList<>();
        n.path("tree").forEach(e -> entries.add(new TreeEntry(e.path("path").asText(), e.path("type").asText(),
                e.path("size").asLong(0))));
        return new Tree(entries, n.path("truncated").asBoolean(false));
    }

    public String getFileContent(String token, String fullName, String path, String ref) {
        String[] parts = fullName.split("/", 2);
        URI uri = UriComponentsBuilder.fromUriString(properties.apiBaseUrl())
                .path("/repos/{owner}/{name}/contents/").path(path)
                .queryParam("ref", ref)
                .buildAndExpand(parts[0], parts[1])
                .encode()
                .toUri();
        byte[] bytes = call(() -> api.get().uri(uri)
                .header(HttpHeaders.ACCEPT, "application/vnd.github.raw")
                .headers(h -> auth(h, token)).retrieve().body(byte[].class));
        if (bytes == null) {
            return "";
        }
        if (bytes.length > properties.maxFileBytes()) {
            throw ApiException.badRequest("File " + path + " exceeds the maximum size of " + properties.maxFileBytes() + " bytes");
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }

    /** Revokes the OAuth grant so that disconnecting also invalidates the token at GitHub. Best effort. */
    public void revokeGrant(String token) {
        try {
            api.method(org.springframework.http.HttpMethod.DELETE)
                    .uri("/applications/{clientId}/grant", properties.clientId())
                    .headers(h -> h.setBasicAuth(properties.clientId(), properties.clientSecret()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(java.util.Map.of("access_token", token))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RuntimeException ignored) {
            // The local token is deleted regardless; GitHub-side revocation is best effort.
        }
    }

    private static RepoInfo repo(JsonNode r) {
        return new RepoInfo(r.path("id").asLong(), r.path("full_name").asText(), r.path("description").asText(null),
                r.path("default_branch").asText("main"), r.path("language").asText(null),
                r.path("private").asBoolean(false), r.path("html_url").asText(),
                r.path("stargazers_count").asInt(0), r.path("updated_at").asText(null));
    }

    private static void auth(HttpHeaders headers, String token) {
        if (token != null && !token.isBlank()) {
            headers.setBearerAuth(token);
        }
    }

    private static <T> T call(java.util.function.Supplier<T> request) {
        try {
            return request.get();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ApiException(HttpStatus.NOT_FOUND, "GITHUB_NOT_FOUND",
                    "Repository or file not found on GitHub (private repositories require a connected account with access)");
        } catch (HttpClientErrorException.Unauthorized ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "GITHUB_UNAUTHORIZED",
                    "GitHub rejected the stored credentials. Please reconnect your GitHub account.");
        } catch (HttpClientErrorException.Forbidden | HttpClientErrorException.TooManyRequests ex) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "GITHUB_RATE_LIMITED",
                    "GitHub API rate limit reached or access denied. Connect your account or retry later.");
        } catch (RestClientResponseException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_ERROR", "GitHub API error (" + ex.getStatusCode().value() + ")");
        } catch (ResourceAccessException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "GITHUB_UNREACHABLE", "Could not reach GitHub");
        }
    }
}
