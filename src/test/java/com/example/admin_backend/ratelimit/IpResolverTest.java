package com.example.admin_backend.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IpResolverTest {
    private final IpResolver ipResolver = new IpResolver();

    @Test
    void xForwardedForHeaderIfPresentTest() {
        var request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("203.0.113.5, 10.0.0.1");

        assertThat(ipResolver.resolve(request)).isEqualTo("203.0.113.5");
    }

    @Test
    void fallBackToXRealIpIfNoForwardedForTest() {
        var request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn("198.51.100.7");

        assertThat(ipResolver.resolve(request)).isEqualTo("198.51.100.7");
    }

    @Test
    void fallBackToRemoteAddrIfNoHeadersTest() {
        var request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn(null);
        when(request.getHeader("X-Real-IP")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("127.0.0.1");

        assertThat(ipResolver.resolve(request)).isEqualTo("127.0.0.1");
    }

    @Test
    void ignoreUnknownHeaderValueTest() {
        var request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For")).thenReturn("unknown");
        when(request.getHeader("X-Real-IP")).thenReturn(null);
        when(request.getRemoteAddr()).thenReturn("192.168.1.1");

        assertThat(ipResolver.resolve(request)).isEqualTo("192.168.1.1");
    }
}
