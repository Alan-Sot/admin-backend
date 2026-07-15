package com.example.admin_backend.config;

import com.example.admin_backend.ratelimit.BucketService;
import com.example.admin_backend.ratelimit.IpResolver;
import com.example.admin_backend.ratelimit.RateLimitFilter;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.security.JwtAuthFilter;
import com.example.admin_backend.security.JwtProvider;
import com.example.admin_backend.service.AuthService;
import com.example.admin_backend.service.RefreshTokenService;
import com.example.admin_backend.service.UserService;
import com.example.admin_backend.service.impl.AuthServiceImpl;
import com.example.admin_backend.service.impl.RefreshTokenServiceImpl;
import com.example.admin_backend.service.impl.UserDetailsServiceImpl;
import com.example.admin_backend.service.impl.UserServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.lettuce.core.RedisClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.security.SecureRandom;

@Configuration
public class AppConfig {
    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    @Bean
    public UserService userService(UserRepository userRepository, PasswordEncoder passwordEncoder, RefreshTokenService refreshTokenService) {
        return new UserServiceImpl(userRepository, passwordEncoder, refreshTokenService);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public RefreshTokenService refreshTokenService(StringRedisTemplate redisTemplate) {
        return new RefreshTokenServiceImpl(redisTemplate, new SecureRandom());
    }

    @Bean
    public AuthService authService(AuthenticationManager authenticationManager,
                                   UserRepository userRepository,
                                   JwtProvider jwtProvider,
                                   RefreshTokenService refreshTokenService
                                   ) {
        return new AuthServiceImpl(authenticationManager, userRepository, jwtProvider, refreshTokenService);
    }

    @Bean//???
    public JwtProvider jwtProvider(@Value("${jwt.secret}") String secret, @Value("${jwt.access-token-ttl-minutes}") long accessTokenTtlMinutes) {
        return new JwtProvider(secret, accessTokenTtlMinutes);
    }

    @Bean
    public BucketService bucketService(RedisClient redisClient, RateLimiterConfig rateLimiterConfig) {
        return new BucketService(redisClient, rateLimiterConfig);
    }

    @Bean
    public IpResolver ipResolver() {
        return new IpResolver();
    }

    @Bean
    public RateLimitFilter rateLimitFilter(BucketService bucketService, IpResolver ipResolver, ObjectMapper objectMapper) {
        return new RateLimitFilter(bucketService, ipResolver, objectMapper);
    }

    @Bean
    public JwtAuthFilter jwtAuthFilter(JwtProvider jwtProvider, UserDetailsService userDetailsService) {
        return new JwtAuthFilter(jwtProvider, userDetailsService);
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository userRepository) {
        return new UserDetailsServiceImpl(userRepository);
    }
}
