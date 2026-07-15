package com.example.admin_backend.repository;

import com.example.admin_backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * JpaSpecificationExecutor нужен, чтобы в UserService строить динамический фильтр (поиск по username/email одновременно с пагинацией) без десятка отдельных query-методов.
 */
@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {
    Optional<User> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
}
