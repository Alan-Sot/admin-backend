package com.example.admin_backend.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtProviderTest {
    private JwtProvider jwtProvider;

    @BeforeEach
    void setUp() {
        jwtProvider = new JwtProvider("test-secret-key-must-be-at-least-32-bytes-long", 15);
    }

    @Test
    void generateAccessTokenTest() {
        var token = jwtProvider.generateAccessToken(1L, "Alan", "ADMIN");

        assertThat(token).isNotBlank();
        assertThat(jwtProvider.isValid(token)).isTrue();
    }

    @Test
    void extractUsernameTest() {
        var token = jwtProvider.generateAccessToken(42L, "Alan", "USER");

        assertThat(jwtProvider.extractUsername(token)).isEqualTo("Alan");
    }

    @Test
    void extractRoleTest() {
        var token = jwtProvider.generateAccessToken(42L, "Alan", "ADMIN");

        assertThat(jwtProvider.extractRole(token)).isEqualTo("ADMIN");
    }

    @Test
    void isValidWithInvalidTokenTest() {
        assertThat(jwtProvider.isValid("not-a-real-jwt-token")).isFalse();
    }

    @Test
    void isValidWithDifferentSecretTest() {
        var otherProvider = new JwtProvider("completely-different-secret-key-32-bytes-min", 15);
        var token = otherProvider.generateAccessToken(1L, "Alan", "USER");

        assertThat(jwtProvider.isValid(token)).isFalse();
    }

    @Test
    void isValidWithExpiredTokenTest() throws InterruptedException {
        var shortLivedProvider = new JwtProvider("test-secret-key-must-be-at-least-32-bytes-long", 0);
        var token = shortLivedProvider.generateAccessToken(1L, "Alan", "USER");

        Thread.sleep(50);

        assertThat(shortLivedProvider.isValid(token)).isFalse();
    }

    @Test
    void getAccessTokenTtlSecondsConvertMinutesToSecondsTest() {
        assertThat(jwtProvider.getAccessTokenTtlSeconds()).isEqualTo(15 * 60);
    }
}
