package com.example.admin_backend.service;

import com.example.admin_backend.dto.request.CreateUserRequest;
import com.example.admin_backend.dto.request.UpdateUserRequest;
import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    Page<User> findAll(String search, Pageable pageable);
    User findById(Long id);
    User create(CreateUserRequest req);
    User update(Long id, UpdateUserRequest req);
    User changeRole(Long id, Role newRole);
    void delete(Long Id);
}
