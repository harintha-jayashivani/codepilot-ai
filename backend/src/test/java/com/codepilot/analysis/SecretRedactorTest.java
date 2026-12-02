package com.codepilot.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SecretRedactorTest {

    private final SecretRedactor redactor = new SecretRedactor();

    @Test
    void redactsAssignedSecretsKeepingStructure() {
        String out = redactor.redact("String password = \"hunter2secret\";\nint x = 1;");
        assertThat(out).isEqualTo("String password = \"[REDACTED]\";\nint x = 1;");
    }

    @Test
    void redactsWellKnownTokenFormats() {
        String out = redactor.redact("k = 'AKIAABCDEFGHIJKLMNOP'\nt = ghp_abcdefghijklmnopqrstuvwxyz0123456789AB");
        assertThat(out).doesNotContain("AKIA").doesNotContain("ghp_").contains("[REDACTED]");
    }

    @Test
    void redactsPrivateKeysPreservingLineCount() {
        String src = "a\n-----BEGIN RSA PRIVATE KEY-----\nabc\ndef\n-----END RSA PRIVATE KEY-----\nb";
        String out = redactor.redact(src);
        assertThat(out).doesNotContain("abc");
        assertThat(out.split("\n", -1)).hasSameSizeAs(src.split("\n", -1));
    }

    @Test
    void leavesOrdinaryCodeUntouched() {
        String src = "def password_strength(p):\n    return len(p)";
        assertThat(redactor.redact(src)).isEqualTo(src);
    }
}
