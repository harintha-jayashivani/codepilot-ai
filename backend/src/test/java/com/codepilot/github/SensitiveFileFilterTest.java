package com.codepilot.github;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SensitiveFileFilterTest {

    private final SensitiveFileFilter filter = new SensitiveFileFilter();

    @ParameterizedTest
    @ValueSource(strings = {".env", "config/.env.production", "certs/server.pem", "deploy/id_rsa", ".npmrc",
            "src/secrets.py", "gcp/service-account.json", "infra/prod.tfstate", "config/credentials.yml",
            ".aws/config", "keys/app.key"})
    void blocksSensitiveFiles(String path) {
        assertThat(filter.isAllowed(path)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"node_modules/x/index.js", "target/classes/A.java", "dist/app.js", ".git/config"})
    void ignoresVendoredAndBuildOutput(String path) {
        assertThat(filter.isIgnored(path)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"src/main/java/App.java", "app/main.py", "web/src/index.ts", "README.md"})
    void allowsOrdinarySource(String path) {
        assertThat(filter.isAllowed(path)).isTrue();
    }
}
