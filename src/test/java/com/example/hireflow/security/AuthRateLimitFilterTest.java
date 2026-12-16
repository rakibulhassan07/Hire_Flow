package com.example.hireflow.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class AuthRateLimitFilterTest {

    @Test
    void blocksRequestsBeyondConfiguredThresholdAndAllowsHealth() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(true, 2, 60);
        FilterChain chain = mock(FilterChain.class);

        for (int i = 0; i < 2; i++) {
            MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/v1/auth/login");
            req.setRemoteAddr("10.0.0.1");
            MockHttpServletResponse res = new MockHttpServletResponse();
            filter.doFilter(req, res, chain);
            assertEquals(200, res.getStatus());
        }

        MockHttpServletRequest blockedReq = new MockHttpServletRequest("POST", "/api/v1/auth/login");
        blockedReq.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse blockedRes = new MockHttpServletResponse();
        filter.doFilter(blockedReq, blockedRes, chain);
        assertEquals(429, blockedRes.getStatus());
        verify(chain, times(2)).doFilter(any(), any());

        MockHttpServletRequest healthReq = new MockHttpServletRequest("GET", "/api/v1/health");
        healthReq.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse healthRes = new MockHttpServletResponse();
        filter.doFilter(healthReq, healthRes, chain);
        assertEquals(200, healthRes.getStatus());
        verify(chain, times(3)).doFilter(any(), any());
    }
}
