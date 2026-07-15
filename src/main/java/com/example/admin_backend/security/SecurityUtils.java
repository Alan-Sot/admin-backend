package com.example.admin_backend.security;

import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {
    public static CustomUserDetails getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new IllegalStateException("Нет авторизованного пользователя в контексте");
        }
        return userDetails;
    }
}
