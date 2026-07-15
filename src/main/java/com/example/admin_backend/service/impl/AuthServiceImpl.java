package com.example.admin_backend.service.impl;

import com.example.admin_backend.dto.request.LoginRequest;
import com.example.admin_backend.dto.response.TokenResponse;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.exception.UserNotFoundException;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.security.CustomUserDetails;
import com.example.admin_backend.security.JwtProvider;
import com.example.admin_backend.service.AuthService;
import com.example.admin_backend.service.RefreshTokenService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;

public class AuthServiceImpl implements AuthService {
    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtProvider jwtProvider;
    private final RefreshTokenService refreshTokenService;

    public AuthServiceImpl(AuthenticationManager authenticationManager,
                           UserRepository userRepository,
                           JwtProvider jwtProvider,
                           RefreshTokenService refreshTokenService) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.jwtProvider = jwtProvider;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest req) {
        var auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        req.getUsername(),
                        req.getPassword()
                )
        );

        var userDetails = (CustomUserDetails) auth.getPrincipal();
        return issueTokenPair(userDetails.getUser());
    }

    @Override
    @Transactional(readOnly = true)
    public TokenResponse refresh(String rawRefreshToken) {
        var rotation = refreshTokenService.rotate(rawRefreshToken);

        var user = userRepository.findById(rotation.userId())
                .orElseThrow(() -> new UserNotFoundException("Пользователь не найден"));

        var accessToken = jwtProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole().name());

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rotation.newRefreshToken())
                .tokenType("Bearer")
                .expiresInSeconds(jwtProvider.getAccessTokenTtlSeconds())
                .build();
    }

    @Override
    public void logout(String rawRefreshToken) {
        refreshTokenService.revoke(rawRefreshToken);
    }

    @Override
    public void logoutAll(Long userId) {
        refreshTokenService.revokeAll(userId);
    }

    private TokenResponse issueTokenPair(User user) {
        var accessToken = jwtProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole().name());
        var refreshToken = refreshTokenService.issue(user.getId());

        return TokenResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresInSeconds(jwtProvider.getAccessTokenTtlSeconds())
                .build();
    }
}
