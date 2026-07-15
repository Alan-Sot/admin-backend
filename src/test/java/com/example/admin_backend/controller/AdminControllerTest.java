package com.example.admin_backend.controller;

import com.example.admin_backend.entity.Role;
import com.example.admin_backend.entity.User;
import com.example.admin_backend.exception.ExceptionHandler;
import com.example.admin_backend.exception.UserNotFoundException;
import com.example.admin_backend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.aMapWithSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
public class AdminControllerTest {
    @Mock
    private UserService userService;
    private MockMvc mockMvc;
    private User sampleUser;

    @BeforeEach
    void setUp() {
        var adminController = new AdminController();
        ReflectionTestUtils.setField(adminController, "userService", userService);

        mockMvc = MockMvcBuilders.standaloneSetup(adminController)
                .setControllerAdvice(new ExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();

        sampleUser = User.builder()
                .id(1L)
                .username("Alan")
                .email("Alan@example.com")
                .passwordHash("hash")
                .role(Role.USER)
                .enabled(true)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Test
    void listUsersTest() throws Exception {
        when(userService.findAll(any(), any()))
                .thenReturn(new PageImpl<>(List.of(sampleUser), PageRequest.of(0, 20), 1));

        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].username").value("Alan"))
                .andExpect(jsonPath("$.content[0].email").value("Alan@example.com"))
                .andExpect(jsonPath("$.content[0].role").value("USER"))
                .andExpect(jsonPath("$.content[0].enabled").value(true))
                .andExpect(jsonPath("$.content[0]", aMapWithSize(6)))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void getByIdTest() throws Exception {
        when(userService.findById(1L)).thenReturn(sampleUser);

        mockMvc.perform(get("/admin/users/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("Alan"));
    }

    @Test
    void notExistUserGetByIdTest() throws Exception {
        when(userService.findById(99L)).thenThrow(new UserNotFoundException("не найден"));

        mockMvc.perform(get("/admin/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("USER_NOT_FOUND"));
    }

    @Test
    void currentCreateTest() throws Exception {
        when(userService.create(any())).thenReturn(sampleUser);

        mockMvc.perform(post("/admin/users")
                        .contentType("application/json")
                        .content("""
                                {"username":"Alan","email":"Alan@example.com","password":"password123","role":"USER"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("Alan"));
    }

    @Test
    void invalidCreateTest() throws Exception {
        mockMvc.perform(post("/admin/users")
                        .contentType("application/json")
                        .content("""
                                {"username":"Alan","email":"not-an-email","password":"password123","role":"USER"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteTest() throws Exception {
        mockMvc.perform(delete("/admin/users/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void changeRoleTest() throws Exception {
        sampleUser.setRole(Role.ADMIN);
        when(userService.changeRole(1L, Role.ADMIN)).thenReturn(sampleUser);

        mockMvc.perform(put("/admin/users/1")
                        .contentType("application/json")
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }
}
