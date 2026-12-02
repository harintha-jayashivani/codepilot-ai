-- CodePilot AI initial schema

CREATE TABLE users (
    id              BIGSERIAL PRIMARY KEY,
    email           VARCHAR(255) NOT NULL,
    password_hash   VARCHAR(100) NOT NULL,
    display_name    VARCHAR(100) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'USER',
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'))
);

CREATE TABLE user_settings (
    user_id             BIGINT PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    theme               VARCHAR(10) NOT NULL DEFAULT 'DARK',
    default_language    VARCHAR(20) NOT NULL DEFAULT 'JAVA',
    store_source_code   BOOLEAN     NOT NULL DEFAULT TRUE,
    test_framework_js   VARCHAR(20) NOT NULL DEFAULT 'VITEST',
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_settings_theme CHECK (theme IN ('DARK', 'LIGHT', 'SYSTEM')),
    CONSTRAINT ck_settings_js_fw CHECK (test_framework_js IN ('JEST', 'VITEST'))
);

CREATE TABLE connected_accounts (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider            VARCHAR(20)  NOT NULL,
    provider_user_id    VARCHAR(64)  NOT NULL,
    provider_login      VARCHAR(100) NOT NULL,
    avatar_url          VARCHAR(500),
    access_token_enc    TEXT         NOT NULL,
    scopes              VARCHAR(255),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_connected_user_provider UNIQUE (user_id, provider)
);

CREATE TABLE repositories (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    github_id           BIGINT       NOT NULL,
    full_name           VARCHAR(255) NOT NULL,
    description         TEXT,
    default_branch      VARCHAR(255) NOT NULL,
    primary_language    VARCHAR(50),
    is_private          BOOLEAN      NOT NULL DEFAULT FALSE,
    html_url            VARCHAR(500) NOT NULL,
    stars               INTEGER      NOT NULL DEFAULT 0,
    last_analyzed_at    TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uq_repositories_user_github UNIQUE (user_id, github_id)
);

CREATE TABLE code_analyses (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    repository_id       BIGINT       REFERENCES repositories (id) ON DELETE SET NULL,
    analysis_type       VARCHAR(30)  NOT NULL,
    language            VARCHAR(20)  NOT NULL,
    title               VARCHAR(255) NOT NULL,
    file_name           VARCHAR(255),
    source_code         TEXT,
    source_hash         VARCHAR(64)  NOT NULL,
    line_count          INTEGER      NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    summary             TEXT,
    quality_score       INTEGER,
    result_json         JSONB,
    ai_provider         VARCHAR(30),
    ai_model            VARCHAR(60),
    input_tokens        BIGINT,
    output_tokens       BIGINT,
    duration_ms         BIGINT,
    error_message       VARCHAR(1000),
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_analysis_type CHECK (analysis_type IN ('REVIEW', 'BUG_DETECTION', 'EXPLANATION', 'TEST_GENERATION', 'REPOSITORY')),
    CONSTRAINT ck_analysis_language CHECK (language IN ('JAVA', 'PYTHON', 'JAVASCRIPT', 'TYPESCRIPT', 'MIXED')),
    CONSTRAINT ck_analysis_status CHECK (status IN ('COMPLETED', 'PARTIAL', 'FAILED')),
    CONSTRAINT ck_quality_score CHECK (quality_score IS NULL OR (quality_score BETWEEN 0 AND 100))
);

CREATE INDEX idx_analyses_user_created ON code_analyses (user_id, created_at DESC);
CREATE INDEX idx_analyses_user_type ON code_analyses (user_id, analysis_type);
CREATE INDEX idx_analyses_user_language ON code_analyses (user_id, language);
CREATE INDEX idx_analyses_repository ON code_analyses (repository_id);

CREATE TABLE analysis_findings (
    id                  BIGSERIAL PRIMARY KEY,
    analysis_id         BIGINT       NOT NULL REFERENCES code_analyses (id) ON DELETE CASCADE,
    source              VARCHAR(10)  NOT NULL,
    rule_id             VARCHAR(100),
    title               VARCHAR(255) NOT NULL,
    description         TEXT         NOT NULL,
    severity            VARCHAR(10)  NOT NULL,
    category            VARCHAR(30)  NOT NULL,
    file_name           VARCHAR(500),
    line_start          INTEGER,
    line_end            INTEGER,
    explanation         TEXT,
    recommendation      TEXT,
    suggested_code      TEXT,
    CONSTRAINT ck_finding_source CHECK (source IN ('STATIC', 'AI')),
    CONSTRAINT ck_finding_severity CHECK (severity IN ('CRITICAL', 'HIGH', 'MEDIUM', 'LOW', 'INFO')),
    CONSTRAINT ck_finding_lines CHECK (line_start IS NULL OR line_start > 0)
);

CREATE INDEX idx_findings_analysis ON analysis_findings (analysis_id);
CREATE INDEX idx_findings_severity ON analysis_findings (severity);
CREATE INDEX idx_findings_category ON analysis_findings (category);

CREATE TABLE generated_tests (
    id                  BIGSERIAL PRIMARY KEY,
    analysis_id         BIGINT       NOT NULL REFERENCES code_analyses (id) ON DELETE CASCADE,
    framework           VARCHAR(30)  NOT NULL,
    test_name           VARCHAR(255) NOT NULL,
    test_type           VARCHAR(20)  NOT NULL,
    description         TEXT         NOT NULL,
    code                TEXT         NOT NULL,
    explanation         TEXT,
    position            INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT ck_test_type CHECK (test_type IN ('NORMAL', 'EDGE_CASE', 'BOUNDARY', 'INVALID_INPUT', 'EXCEPTION'))
);

CREATE INDEX idx_generated_tests_analysis ON generated_tests (analysis_id);

CREATE TABLE analysis_messages (
    id                  BIGSERIAL PRIMARY KEY,
    analysis_id         BIGINT       NOT NULL REFERENCES code_analyses (id) ON DELETE CASCADE,
    role                VARCHAR(10)  NOT NULL,
    content             TEXT         NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_message_role CHECK (role IN ('USER', 'ASSISTANT'))
);

CREATE INDEX idx_messages_analysis ON analysis_messages (analysis_id, created_at);

-- Activity log used for the timeline / "recent activity" views.
-- analysis_id is nullable so that DELETED events survive removal of the analysis.
CREATE TABLE analysis_history (
    id                  BIGSERIAL PRIMARY KEY,
    user_id             BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    analysis_id         BIGINT       REFERENCES code_analyses (id) ON DELETE SET NULL,
    event_type          VARCHAR(20)  NOT NULL,
    analysis_type       VARCHAR(30),
    description         VARCHAR(500) NOT NULL,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT ck_history_event CHECK (event_type IN ('CREATED', 'FOLLOW_UP', 'DELETED', 'REPO_ANALYZED'))
);

CREATE INDEX idx_history_user_created ON analysis_history (user_id, created_at DESC);
