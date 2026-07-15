package com.example.admin_backend.service;

/**
 * Refresh-токены НЕ являются JWT - это просто случайная строка (opaque token),
 * которая используется как ключ поиска сессии в Redis.
 *
 * Формат ключа в Redis: "refresh:{userId}:{tokenId}" -> значение "valid", TTL = срок жизни токена.
 * Ротация: при каждом /api/auth/refresh старый токен удаляется и выдаётся новый.
 */
public interface RefreshTokenService {
    String issue(Long userId);
    RotationResult rotate(String rawToken);
    void revoke(String rawToken);
    void revokeAll(Long userId);

}
