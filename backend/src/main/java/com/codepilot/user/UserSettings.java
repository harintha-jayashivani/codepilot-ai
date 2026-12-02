package com.codepilot.user;

import com.codepilot.common.Language;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "user_settings")
public class UserSettings {

    public enum Theme { DARK, LIGHT, SYSTEM }

    public enum JsTestFramework { JEST, VITEST }

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Theme theme = Theme.DARK;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_language", nullable = false)
    private Language defaultLanguage = Language.JAVA;

    @Column(name = "store_source_code", nullable = false)
    private boolean storeSourceCode = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "test_framework_js", nullable = false)
    private JsTestFramework testFrameworkJs = JsTestFramework.VITEST;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected UserSettings() {
    }

    public UserSettings(Long userId) {
        this.userId = userId;
    }

    @PrePersist
    @PreUpdate
    void touch() {
        updatedAt = Instant.now();
    }

    public Long getUserId() { return userId; }
    public Theme getTheme() { return theme; }
    public Language getDefaultLanguage() { return defaultLanguage; }
    public boolean isStoreSourceCode() { return storeSourceCode; }
    public JsTestFramework getTestFrameworkJs() { return testFrameworkJs; }

    public void setTheme(Theme theme) { this.theme = theme; }
    public void setDefaultLanguage(Language defaultLanguage) { this.defaultLanguage = defaultLanguage; }
    public void setStoreSourceCode(boolean storeSourceCode) { this.storeSourceCode = storeSourceCode; }
    public void setTestFrameworkJs(JsTestFramework testFrameworkJs) { this.testFrameworkJs = testFrameworkJs; }
}
