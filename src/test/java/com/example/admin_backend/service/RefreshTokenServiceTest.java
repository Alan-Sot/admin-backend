package com.example.admin_backend.service;

import com.example.admin_backend.exception.InvalidRefreshTokenException;
import com.example.admin_backend.service.impl.RefreshTokenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {
    @Mock
    private StringRedisTemplate redisTemplate;
    @Mock
    private ValueOperations<String, String> valueOperations;
    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenServiceImpl(redisTemplate, new SecureRandom());
        ReflectionTestUtils.setField(refreshTokenService, "refreshTokenTtlDays", 30L);
    }

    @Test
    void issueTest() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        String token = refreshTokenService.issue(7L);

        // Токен должен быть в формате "userId:randomPart"
        assertThat(token).startsWith("7:");
        verify(valueOperations).set(startsWith("refresh:7:"), eq("valid"), eq(Duration.ofDays(30)));
    }

    @Test
    void rotateTest() {
        when(redisTemplate.hasKey(anyString())).thenReturn(true);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        var result = refreshTokenService.rotate("5:oldTokenId");

        assertThat(result.userId()).isEqualTo(5L);
        assertThat(result.newRefreshToken()).startsWith("5:");
        verify(redisTemplate).delete("refresh:5:oldTokenId");
        verify(valueOperations).set(startsWith("refresh:5:"), eq("valid"), any(Duration.class));
    }

    @Test
    void rotateWhenTokenNotFoundTest() {
        when(redisTemplate.hasKey(anyString())).thenReturn(false);

        assertThatThrownBy(() -> refreshTokenService.rotate("5:nonExistentToken")).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void rotateWhenTokenFormatIsInvalidTest() {
        assertThatThrownBy(() -> refreshTokenService.rotate("not-a-valid-format")).isInstanceOf(InvalidRefreshTokenException.class);
    }

    @Test
    void revokeTest() {
        refreshTokenService.revoke("3:someTokenId");

        verify(redisTemplate).delete("refresh:3:someTokenId");
    }

    @Test
    void revokeAllTest() {
        var keys = Set.of("refresh:9:tokenA", "refresh:9:tokenB");
        when(redisTemplate.keys("refresh:9:*")).thenReturn(keys);

        refreshTokenService.revokeAll(9L);

        verify(redisTemplate).delete(keys);
    }

    @Test
    void revokeAllWhenNoKeysFoundTest() {
        when(redisTemplate.keys("refresh:9:*")).thenReturn(Set.of());

        refreshTokenService.revokeAll(9L);

        verify(redisTemplate, never()).delete(anySet());
    }
}
