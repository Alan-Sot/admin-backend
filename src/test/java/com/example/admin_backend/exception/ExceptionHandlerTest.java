package com.example.admin_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

public class ExceptionHandlerTest {
    private final ExceptionHandler handler = new ExceptionHandler();

    @Test
    void handleUserNotFoundTest() {
        var response = handler.handleUserNotFound(new UserNotFoundException("Пользователь не найден"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getError()).isEqualTo("USER_NOT_FOUND");
        assertThat(response.getBody().getMessage()).isEqualTo("Пользователь не найден");
    }

    @Test
    void handleUserExistsTest() {
        var response = handler.handleUserExists(new UserAlreadyExistsException("Уже существует"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody().getError()).isEqualTo("USER_ALREADY_EXISTS");
    }

    @Test
    void handleRateLimitTest() {
        var response = handler.handleRateLimit(new RateLimitExceededException("Слишком много запросов", 42));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS);
        assertThat(response.getHeaders().getFirst("Retry-After")).isEqualTo("42");
        assertThat(response.getBody().getError()).isEqualTo("RATE_LIMIT_EXCEEDED");
    }

    @Test
    void handleUnknownTest() {
        var response = handler.handleUnknown(new RuntimeException("some internal secret detail"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().getMessage()).isEqualTo("Внутренняя ошибка сервера");
    }

    @Test
    void handleAccessDeniedTest() {
        var response = handler.handleAccessDenied(new org.springframework.security.access.AccessDeniedException("denied"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody().getError()).isEqualTo("ACCESS_DENIED");
    }

    @Test
    void handleBadCredentialsTest() {
        var response = handler.handleBadCredentials(new org.springframework.security.authentication.BadCredentialsException("bad creds"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().getError()).isEqualTo("BAD_CREDENTIALS");
        assertThat(response.getBody().getMessage()).isEqualTo("Неверный логин или пароль");
    }

    @Test
    void handleAuthExceptionTest() {
        var response = handler.handleAuthException(new InvalidRefreshTokenException("токен истёк"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody().getError()).isEqualTo("UNAUTHORIZED");
        assertThat(response.getBody().getMessage()).isEqualTo("токен истёк");
    }
}
