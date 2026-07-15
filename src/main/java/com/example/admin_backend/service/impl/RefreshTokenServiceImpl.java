package com.example.admin_backend.service.impl;

import com.example.admin_backend.exception.InvalidRefreshTokenException;
import com.example.admin_backend.service.RefreshTokenService;
import com.example.admin_backend.service.RotationResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;

public class RefreshTokenServiceImpl implements RefreshTokenService {
    private final StringRedisTemplate redisTemplate;
    private final SecureRandom secureRandom;
    @Value("${jwt.refresh-token-ttl-days}")
    private long refreshTokenTtlDays;
    private static final String KEY_PREFIX = "refresh:";

    public RefreshTokenServiceImpl(StringRedisTemplate redisTemplate, SecureRandom secureRandom) {
        this.redisTemplate = redisTemplate;
        this.secureRandom = secureRandom;
    }

    @Override
    public String issue(Long userId) {
        var tokenId = generateRandomToken();
        var key = buildKey(userId, tokenId);
        redisTemplate.opsForValue().set(key, "valid", Duration.ofDays(refreshTokenTtlDays));
        return userId + ":" + tokenId;
    }

    @Override
    public RotationResult rotate(String rawToken) {
        var userId = extractUserId(rawToken);
        var tokenId = extractTokenId(rawToken);
        var key = buildKey(userId, tokenId);

        var exists = redisTemplate.hasKey(key);

        if (exists == null || !exists) {
            throw new InvalidRefreshTokenException("Refresh-токен недействителен или истёк");
        }

        redisTemplate.delete(key);
        var newToken = issue(userId);

        return new RotationResult(userId, newToken);
    }

    @Override
    public void revoke(String rawToken) {
        var userId = extractUserId(rawToken);
        var tokenId = extractTokenId(rawToken);
        redisTemplate.delete(buildKey(userId, tokenId));
    }

    @Override
    public void revokeAll(Long userId) {
        var keys = redisTemplate.keys(KEY_PREFIX + userId + ":*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    private String generateRandomToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String buildKey(long userId, String tokenId) {
        return KEY_PREFIX + userId + ":" + tokenId;
    }

    private long extractUserId(String rawToken) {
        try {
            return Long.parseLong(rawToken.split(":")[0]);
        } catch (Exception e) {
            throw new InvalidRefreshTokenException("Некорректный формат refresh-токена");
        }
    }

    private String extractTokenId(String rawToken) {
        String[] parts = rawToken.split(":", 2);
        if (parts.length != 2) {
            throw new InvalidRefreshTokenException("Некорректный формат refresh-токена");
        }
        return parts[1];
    }
}
