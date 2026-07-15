package com.example.admin_backend.security;

import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecurityUtilsTest {
    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getCurrentUserTest() {
        var user = User.builder().id(5L).username("Alan").passwordHash("h").role(Role.ADMIN).enabled(true).build();
        var userDetails = new CustomUserDetails(user);
        var authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authentication);

        var result = SecurityUtils.getCurrentUser();

        assertThat(result.getUserId()).isEqualTo(5L);
        assertThat(result.getUsername()).isEqualTo("Alan");
    }

    @Test
    void getCurrentUserThrowExcTest() {
        assertThatThrownBy(SecurityUtils::getCurrentUser).isInstanceOf(IllegalStateException.class);
    }
}
