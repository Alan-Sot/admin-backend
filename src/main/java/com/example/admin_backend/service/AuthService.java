package com.example.admin_backend.service;


import com.example.admin_backend.dto.request.LoginRequest;
import com.example.admin_backend.dto.response.TokenResponse;

public interface AuthService {
    TokenResponse login(LoginRequest req);
    TokenResponse refresh(String refreshToken);
    void logout(String refreshToken);
    void logoutAll(Long userId);
}
