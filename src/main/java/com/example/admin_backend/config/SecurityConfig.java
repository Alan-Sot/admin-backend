package com.example.admin_backend.config;

import com.example.admin_backend.ratelimit.RateLimitFilter;
import com.example.admin_backend.security.JwtAuthFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;
    private final RateLimitFilter rateLimitFilter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // JWT + чистый REST API - CSRF не нужен, т.к. нет сессионных cookie
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // login/refresh/logout доступны без access-токена (иначе его неоткуда взять)
                        .requestMatchers("/auth/login", "/auth/refresh", "/auth/logout").permitAll()
                        // logout-all требует авторизации - нужно знать userId из access-токена
                        .requestMatchers("/auth/logout-all").authenticated()
                        // health-check для docker/оркестратора
                        .requestMatchers("/actuator/health/**").permitAll()
                        // документация API
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // всё под /api/admin/** - только для ADMIN
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated()
                )
                // Rate limiter - самый первый: режем лишний трафик ещё до аутентификации
                .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
                // JWT-фильтр - разбирает токен и кладёт Authentication в контекст
                .addFilterAfter(jwtAuthFilter, RateLimitFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
