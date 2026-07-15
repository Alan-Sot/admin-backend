package com.example.admin_backend.ratelimit;

import jakarta.servlet.http.HttpServletRequest;

public class IpResolver {
    private static final String[] HEADERS_TO_CHECK = {
            "X-Forwarded-For",
            "X-Real-IP"
    };

    public String resolve(HttpServletRequest request) {
        for (String header : HEADERS_TO_CHECK) {
            var value = request.getHeader(header);
            if (value != null && !value.isBlank() && !"unknown".equalsIgnoreCase(value)) {
                // X-Forwarded-For может содержать цепочку "client, proxy1, proxy2", берём первый
                return value.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
