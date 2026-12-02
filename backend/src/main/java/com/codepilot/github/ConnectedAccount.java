package com.codepilot.github;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

/** A linked third-party account. The access token is stored AES-GCM encrypted and never leaves the backend. */
@Entity
@Table(name = "connected_accounts")
public class ConnectedAccount {

    public static final String GITHUB = "GITHUB";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String provider;

    @Column(name = "provider_user_id", nullable = false)
    private String providerUserId;

    @Column(name = "provider_login", nullable = false)
    private String providerLogin;

    @Column(name = "avatar_url")
    private String avatarUrl;

    @Column(name = "access_token_enc", nullable = false)
    private String accessTokenEncrypted;

    private String scopes;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ConnectedAccount() {
    }

    public ConnectedAccount(Long userId, String provider) {
        this.userId = userId;
        this.provider = provider;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public void update(String providerUserId, String login, String avatarUrl, String encryptedToken, String scopes) {
        this.providerUserId = providerUserId;
        this.providerLogin = login;
        this.avatarUrl = avatarUrl;
        this.accessTokenEncrypted = encryptedToken;
        this.scopes = scopes;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getProvider() { return provider; }
    public String getProviderUserId() { return providerUserId; }
    public String getProviderLogin() { return providerLogin; }
    public String getAvatarUrl() { return avatarUrl; }
    public String getAccessTokenEncrypted() { return accessTokenEncrypted; }
    public String getScopes() { return scopes; }
    public Instant getCreatedAt() { return createdAt; }
}
