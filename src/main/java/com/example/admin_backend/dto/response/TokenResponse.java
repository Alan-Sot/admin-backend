package com.example.admin_backend.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class TokenResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType; // всегда "Bearer"
    private long expiresInSeconds; // время жизни access-токена, чтобы знать, когда обновляться
}
