package com.hunter.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.SecretKey;

import org.junit.jupiter.api.Test;

class SecurityConfigTest {
    private final SecurityConfig config = new SecurityConfig();

    @Test
    void jwtKeyAcceptsValidBase64SecretWithWhitespace() {
        String validSecret = Base64.getEncoder().encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));
        SecretKey key = config.jwtKey("  " + validSecret + "\n");
        assertThat(key.getAlgorithm()).isEqualTo("HmacSHA256");
        assertThat(key.getEncoded()).hasSize(32);
    }

    @Test
    void jwtKeyRejectsInvalidBase64() {
        assertThatThrownBy(() -> config.jwtKey("not-valid-base64!"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Base64");
    }

    @Test
    void jwtKeyRejectsShortSecret() {
        String shortSecret = Base64.getEncoder().encodeToString("too-short".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> config.jwtKey(shortSecret))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("32 bytes");
    }
}
