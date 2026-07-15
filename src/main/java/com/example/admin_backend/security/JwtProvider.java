package com.example.admin_backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Отвечает только за ACCESS-токены (короткоживущие JWT).
 * Refresh-токены генерируются отдельно как случайные строки в RefreshTokenService -
 * они не JWT, а просто ключ для поиска сессии в Redis, так их проще отзывать.
 */
public class JwtProvider {
    private final SecretKey signingKey;
    private final long accessTokenTtlMillis;

    public JwtProvider(String secret, long accessTokenTtlMinutes) {
        // HMAC-SHA ключ строится из строки секрета в конфиге
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTokenTtlMillis = accessTokenTtlMinutes * 60 * 1000;
    }

    /** Генерирует подписанный JWT с userId, username и ролью внутри claims. */
    public String generateAccessToken(Long userId, String username, String role) {
        var now = new Date();
        var expiry = new Date(now.getTime() + accessTokenTtlMillis);

        return Jwts.builder()
                .subject(username)
                .claim("userId", userId)
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey)
                .compact();
    }

    public long getAccessTokenTtlSeconds() {
        return accessTokenTtlMillis / 1000;
    }
    /** Достаёт claims из токена. Кидает JwtException, если подпись невалидна или истёк срок. */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return parseClaims(token).get("role", String.class);
    }
}
