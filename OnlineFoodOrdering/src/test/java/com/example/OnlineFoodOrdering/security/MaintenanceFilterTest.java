package com.example.OnlineFoodOrdering.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class MaintenanceFilterTest {
    @Test
    void blocksApplicationTrafficIncludingBearerTokensAndPreflight() throws Exception {
        for (String path : new String[]{"/", "/api/auth/login", "/api/auth/skip-login-otp",
                "/api/auth/skip-verification", "/api/auth/forgot-password-otp", "/api/orders",
                "/api/payments", "/api/restaurants", "/error", "/health/", "/health/../api/orders"}) {
            for (String method : new String[]{"GET", "POST", "PUT", "DELETE", "OPTIONS"}) {
                MockHttpServletRequest request = new MockHttpServletRequest(method, path);
                request.addHeader("Authorization", "Bearer existing-token");
                MockHttpServletResponse response = new MockHttpServletResponse();
                MockFilterChain chain = new MockFilterChain();
                new MaintenanceFilter(true).doFilter(request, response, chain);
                assertEquals(503, response.getStatus(), method + " " + path);
                assertNull(chain.getRequest());
                assertEquals("no-store", response.getHeader("Cache-Control"));
            }
        }
    }

    @Test
    void allowsOnlyReadOnlyHealthChecksDuringMaintenance() throws Exception {
        for (String path : new String[]{"/health", "/api/health"}) {
            for (String method : new String[]{"GET", "HEAD", "POST"}) {
                MockHttpServletRequest request = new MockHttpServletRequest(method, path);
                MockHttpServletResponse response = new MockHttpServletResponse();
                MockFilterChain chain = new MockFilterChain();
                new MaintenanceFilter(true).doFilter(request, response, chain);
                if (method.equals("POST")) {
                    assertEquals(503, response.getStatus());
                    assertNull(chain.getRequest());
                } else {
                    assertSame(request, chain.getRequest());
                }
            }
        }
    }

    @Test
    void explicitDisableAllowsNormalSecurityChainToRun() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
        MockFilterChain chain = new MockFilterChain();
        new MaintenanceFilter(false).doFilter(request, new MockHttpServletResponse(), chain);
        assertSame(request, chain.getRequest());
    }
}
