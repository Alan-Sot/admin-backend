package com.example.admin_backend.service.impl;

import com.example.admin_backend.dto.request.CreateUserRequest;
import com.example.admin_backend.dto.request.UpdateUserRequest;
import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.exception.UserAlreadyExistsException;
import com.example.admin_backend.exception.UserNotFoundException;
import com.example.admin_backend.repository.UserRepository;
import com.example.admin_backend.service.RefreshTokenService;
import com.example.admin_backend.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

public class UserServiceImpl implements UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;

    public UserServiceImpl(UserRepository userRepository, PasswordEncoder passwordEncoder, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<User> findAll(String search, Pageable pageable) {
        Specification<User> spec = (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return cb.conjunction(); // условие "всегда true" - без фильтра
            }
            var pattern = "%" + search.toLowerCase() + "%";
            return cb.or(
                    cb.like(cb.lower(root.get("username")), pattern),
                    cb.like(cb.lower(root.get("email")), pattern)
            );
        };
        return userRepository.findAll(spec, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public User findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException("Пользователь с id=" + id + " не найден"));
    }

    @Override
    @Transactional
    public User create(CreateUserRequest req) {
        if (userRepository.existsByUsername(req.getUsername())) {
            throw new UserAlreadyExistsException("Пользователь с username '" + req.getUsername() + "' уже существует");
        }
        if (userRepository.existsByEmail(req.getEmail())) {
            throw new UserAlreadyExistsException("Пользователь с email '" + req.getEmail() + "' уже существует");
        }

        var user = User.builder()
                .username(req.getUsername())
                .email(req.getEmail())
                // Пароль никогда не храним в открытом виде - только BCrypt-хэш
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole())
                .enabled(true)
                .build();

        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User update(Long id, UpdateUserRequest req) {
        var user = findById(id);
        user.setUsername(req.getUsername());
        user.setEmail(req.getEmail());
        user.setEnabled(req.isEnabled());
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public User changeRole(Long id, Role newRole) {
        var user = findById(id);
        user.setRole(newRole);
        return userRepository.save(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        var user = findById(id);
        userRepository.delete(user);
        refreshTokenService.revokeAll(id);
    }
}
