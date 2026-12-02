package com.codepilot.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codepilot.config.SecurityProperties;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;

class TokenEncryptorTest {

    private final TokenEncryptor encryptor = new TokenEncryptor(new SecurityProperties(null, 60, "c", false,
            Base64.getEncoder().encodeToString(new byte[32]), List.of()));

    @Test
    void roundTripsWithRandomIv() {
        String a = encryptor.encrypt("gho_secret");
        String b = encryptor.encrypt("gho_secret");
        assertThat(a).isNotEqualTo(b).doesNotContain("gho_secret");
        assertThat(encryptor.decrypt(a)).isEqualTo("gho_secret");
    }

    @Test
    void detectsTampering() {
        byte[] bytes = Base64.getDecoder().decode(encryptor.encrypt("value"));
        bytes[bytes.length - 1] ^= 1;
        assertThatThrownBy(() -> encryptor.decrypt(Base64.getEncoder().encodeToString(bytes)))
                .isInstanceOf(IllegalStateException.class);
    }
}
