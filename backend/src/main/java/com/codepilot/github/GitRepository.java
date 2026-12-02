package com.codepilot.github;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/** A GitHub repository the user selected for analysis. Only metadata is stored, never repository contents. */
@Entity
@Table(name = "repositories")
public class GitRepository {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "github_id", nullable = false)
    private Long githubId;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    private String description;

    @Column(name = "default_branch", nullable = false)
    private String defaultBranch;

    @Column(name = "primary_language")
    private String primaryLanguage;

    @Column(name = "is_private", nullable = false)
    private boolean privateRepo;

    @Column(name = "html_url", nullable = false)
    private String htmlUrl;

    @Column(nullable = false)
    private int stars;

    @Column(name = "last_analyzed_at")
    private Instant lastAnalyzedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected GitRepository() {
    }

    public GitRepository(Long userId, Long githubId) {
        this.userId = userId;
        this.githubId = githubId;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public void updateFrom(GitHubClient.RepoInfo info) {
        this.fullName = info.fullName();
        this.description = info.description();
        this.defaultBranch = info.defaultBranch();
        this.primaryLanguage = info.language();
        this.privateRepo = info.isPrivate();
        this.htmlUrl = info.htmlUrl();
        this.stars = info.stars();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getGithubId() { return githubId; }
    public String getFullName() { return fullName; }
    public String getDescription() { return description; }
    public String getDefaultBranch() { return defaultBranch; }
    public String getPrimaryLanguage() { return primaryLanguage; }
    public boolean isPrivateRepo() { return privateRepo; }
    public String getHtmlUrl() { return htmlUrl; }
    public int getStars() { return stars; }
    public Instant getLastAnalyzedAt() { return lastAnalyzedAt; }
    public Instant getCreatedAt() { return createdAt; }

    public void setLastAnalyzedAt(Instant lastAnalyzedAt) { this.lastAnalyzedAt = lastAnalyzedAt; }
}
