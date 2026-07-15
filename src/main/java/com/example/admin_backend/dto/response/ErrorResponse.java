package com.example.admin_backend.dto.response;


import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@AllArgsConstructor
public class ErrorResponse {
    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;

    // Заполняется только при ошибках валидации (400) - список конкретных полей с проблемами
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private List<String> details;
}
