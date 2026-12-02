package com.codepilot.github.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

public final class GitHubDtos {

    private GitHubDtos() {
    }

    public record ConnectionStatus(boolean oauthConfigured, boolean connected, String login, String avatarUrl,
                                   String scopes, boolean privateAccess, Instant connectedAt) { }

    public record AuthorizeUrlResponse(String url) { }

    public record RemoteRepository(long githubId, String fullName, String description, String defaultBranch,
                                   String language, boolean isPrivate, String htmlUrl, int stars, String updatedAt,
                                   boolean saved) { }

    public record SavedRepository(Long id, long githubId, String fullName, String description, String defaultBranch,
                                  String language, boolean isPrivate, String htmlUrl, int stars,
                                  Instant lastAnalyzedAt, long analysisCount, Instant createdAt) { }

    public record AddRepositoryRequest(
            @NotBlank @Size(max = 200)
            @Pattern(regexp = "^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$", message = "Use the form owner/repository")
            String fullName) { }

    public record TreeNode(String path, String type, long size, boolean supported, String language) { }

    public record RepositoryTree(Long repositoryId, String fullName, String branch, List<TreeNode> entries,
                                 int hiddenSensitiveCount, boolean truncated) { }

    public record AnalyzeRepositoryRequest(
            @NotEmpty @Size(max = 50) List<@NotBlank @Size(max = 500) String> paths) { }
}
