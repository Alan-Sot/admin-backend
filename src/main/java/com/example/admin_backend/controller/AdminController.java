package com.example.admin_backend.controller;

import com.example.admin_backend.dto.request.ChangeRoleRequest;
import com.example.admin_backend.dto.request.CreateUserRequest;
import com.example.admin_backend.dto.response.PagedResponse;
import com.example.admin_backend.dto.response.UserResponse;
import com.example.admin_backend.service.UserService;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

@RestController
@RequestMapping("admin/users")
public class AdminController {
    @Autowired
    private UserService userService;

    @GetMapping
    public ResponseEntity<PagedResponse<UserResponse>> list(@RequestParam(required = false) String search,
                                                            @ParameterObject Pageable pageable) {
        var page = userService.findAll(search, pageable).map(UserResponse::fromEntity);
        return ResponseEntity.ok(PagedResponse.from(page));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getyById(@PathVariable Long id) {
        return ResponseEntity.ok(UserResponse.fromEntity(userService.findById(id)));
    }

    @PostMapping
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest req) {
        var created = userService.create(req);
        return ResponseEntity.status(201).body(UserResponse.fromEntity(created));
    }

    @PutMapping("/{id}")
    public ResponseEntity<UserResponse> update(@PathVariable Long id, @Valid @RequestBody ChangeRoleRequest req) {
        return ResponseEntity.ok(UserResponse.fromEntity(userService.changeRole(id, req.getRole())));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        userService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
