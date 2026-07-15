package com.example.admin_backend.security;

import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.service.impl.UserDetailsServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserDetailsServiceImplTest {
    @Mock
    private UserRepository userRepository;
    private UserDetailsServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserDetailsServiceImpl(userRepository);
    }

    @Test
    void loadUserByUsernameTest() {
        var user = User.builder().id(1L).username("Alan").passwordHash("hash").role(Role.USER).enabled(true).build();
        when(userRepository.findByUsername("Alan")).thenReturn(Optional.of(user));

        var result = service.loadUserByUsername("Alan");

        assertThat(result.getUsername()).isEqualTo("Alan");
    }

    @Test
    void loadUserByUsernameThrowExcTest() {
        when(userRepository.findByUsername("Alan")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("Alan")).isInstanceOf(UsernameNotFoundException.class);
    }
}
