package com.example.admin_backend.service;

import com.example.admin_backend.dto.request.CreateUserRequest;
import com.example.admin_backend.dto.request.UpdateUserRequest;
import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.exception.UserAlreadyExistsException;
import com.example.admin_backend.exception.UserNotFoundException;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private RefreshTokenService refreshTokenService;
    private UserService userService;
    private User existingUser;

    @BeforeEach
    void setUp() {
        userService = new UserServiceImpl(userRepository, passwordEncoder, refreshTokenService);
        existingUser = User.builder()
                .id(1L)
                .username("Alan")
                .email("Alan@example.com")
                .passwordHash("hash")
                .role(Role.USER)
                .enabled(true)
                .build();
    }

    @Test
    void findByIdTest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        var result = userService.findById(1L);

        assertThat(result.getUsername()).isEqualTo("Alan");
    }

    @Test
    void findByIdWhenNotFoundTest() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.findById(99L)).isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void findAllTest() {
        var page = new PageImpl<>(List.of(existingUser));
        when(userRepository.findAll(any(Specification.class), any(PageRequest.class))).thenReturn(page);

        var result = userService.findAll("Alan", PageRequest.of(0, 10));

        assertThat(result.getContent()).hasSize(1);
        verify(userRepository).findAll(any(Specification.class), any(PageRequest.class));
    }

    @Test
    void createTest() {
        var request = new CreateUserRequest("newuser", "new@example.com", "password123", Role.USER);
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = userService.create(request);

        assertThat(result.getPasswordHash()).isEqualTo("encoded-hash");
        assertThat(result.isEnabled()).isTrue();
        // Проверяем, что в БД никогда не улетает открытый пароль
        assertThat(result.getPasswordHash()).isNotEqualTo("password123");
    }

    @Test
    void createWhenUsernameAlreadyTakenTest() {
        var request = new CreateUserRequest("Alan", "other@example.com", "password123", Role.USER);
        when(userRepository.existsByUsername("Alan")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request)).isInstanceOf(UserAlreadyExistsException.class);

        verify(userRepository, never()).save(any());
    }

    @Test
    void createWhenEmailAlreadyTakenTest() {
        var request = new CreateUserRequest("newuser", "Alan@example.com", "password123", Role.USER);
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("Alan@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.create(request)).isInstanceOf(UserAlreadyExistsException.class);
    }

    @Test
    void updateTest() {
        var request = new UpdateUserRequest("AlanUpdated", "updated@example.com", false);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = userService.update(1L, request);

        assertThat(result.getUsername()).isEqualTo("AlanUpdated");
        assertThat(result.getEmail()).isEqualTo("updated@example.com");
        assertThat(result.isEnabled()).isFalse();
    }

    @Test
    void changeRoleTest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var result = userService.changeRole(1L, Role.ADMIN);

        assertThat(result.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void deleteTest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));

        userService.delete(1L);

        verify(userRepository).delete(existingUser);
        // Удалённый пользователь не должен иметь возможность обновить access-токен
        verify(refreshTokenService).revokeAll(1L);
    }

    @Test
    void deleteWhenUserNotFoundTest() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.delete(99L)).isInstanceOf(UserNotFoundException.class);

        verify(userRepository, never()).delete((User) any());
    }
}
