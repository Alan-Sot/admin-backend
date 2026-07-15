package com.example.admin_backend.service;

import com.example.admin_backend.dto.request.LoginRequest;
import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.exception.UserNotFoundException;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.security.CustomUserDetails;
import com.example.admin_backend.security.JwtProvider;
import com.example.admin_backend.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtProvider jwtProvider;
    @Mock
    private RefreshTokenService refreshTokenService;
    @Mock
    private Authentication authentication;
    private AuthService authService;
    private User testUser;

    @BeforeEach
    void setUp() {
        authService = new AuthServiceImpl(authenticationManager, userRepository, jwtProvider, refreshTokenService);
        testUser = User.builder()
                .id(1L)
                .username("Alan")
                .email("Alan@example.com")
                .passwordHash("hashed")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    @Test
    void loginWithValidCredTest() {
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class))).thenReturn(authentication);
        when(authentication.getPrincipal()).thenReturn(new CustomUserDetails(testUser));
        when(jwtProvider.generateAccessToken(1L, "Alan", "USER")).thenReturn("access-token-123");
        when(jwtProvider.getAccessTokenTtlSeconds()).thenReturn(900L);
        when(refreshTokenService.issue(1L)).thenReturn("1:refresh-token-abc");

        var response = authService.login(new LoginRequest("Alan", "password123"));

        assertThat(response.getAccessToken()).isEqualTo("access-token-123");
        assertThat(response.getRefreshToken()).isEqualTo("1:refresh-token-abc");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresInSeconds()).isEqualTo(900L);
    }

    @Test
    void refreshWithValidCredTest() {
        var rotationResult = new RotationResult(1L, "1:new-refresh-token");
        when(refreshTokenService.rotate("1:old-refresh-token")).thenReturn(rotationResult);
        when(userRepository.findById(1L)).thenReturn(Optional.of(testUser));
        when(jwtProvider.generateAccessToken(1L, "Alan", "USER")).thenReturn("new-access-token");
        when(jwtProvider.getAccessTokenTtlSeconds()).thenReturn(900L);

        var response = authService.refresh("1:old-refresh-token");

        assertThat(response.getAccessToken()).isEqualTo("new-access-token");
        assertThat(response.getRefreshToken()).isEqualTo("1:new-refresh-token");
    }

    @Test
    void refreshWhenUserNoLongerExistsTest() {
        var rotationResult = new RotationResult(999L, "999:new-token");
        when(refreshTokenService.rotate(anyString())).thenReturn(rotationResult);
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refresh("999:old-token"))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void logoutTest() {
        authService.logout("1:some-token");

        verify(refreshTokenService).revoke("1:some-token");
    }

    @Test
    void logoutAllTest() {
        authService.logoutAll(1L);

        verify(refreshTokenService).revokeAll(1L);
    }
}
