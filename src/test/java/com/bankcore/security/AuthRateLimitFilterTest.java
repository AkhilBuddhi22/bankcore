package com.bankcore.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;

class AuthRateLimitFilterTest {

    private AuthRateLimitFilter filter;

    @BeforeEach
    void setUp() {
        filter = new AuthRateLimitFilter();
    }

    private MockHttpServletResponse send(
            String method, String path) throws Exception {

        MockHttpServletRequest request =
                new MockHttpServletRequest(method, path);

        request.setServletPath(path);

        MockHttpServletResponse response =
                new MockHttpServletResponse();

        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        if (response.getStatus() == 429) {
            assertNull(chain.getRequest());
        } else {
            assertNotNull(chain.getRequest());
        }

        return response;
    }

    @Test
    void allowsLoginWithinLimit() throws Exception {
        for (int i = 0; i < 30; i++) {
            assertEquals(200,
                    send("POST", "/api/auth/login").getStatus());
        }
    }

    @Test
    void blocksExcessiveLoginRequests() throws Exception {
        for (int i = 0; i < 30; i++) {
            send("POST", "/api/auth/login");
        }

        MockHttpServletResponse response =
                send("POST", "/api/auth/login");

        assertEquals(429, response.getStatus());
        assertEquals("60", response.getHeader("Retry-After"));
        assertEquals("no-store", response.getHeader("Cache-Control"));
        assertTrue(response.getContentAsString()
                .contains("Too Many Requests"));
    }

    @Test
    void blocksExcessiveRegistrationRequests() throws Exception {
        for (int i = 0; i < 15; i++) {
            send("POST", "/api/auth/register");
        }

        MockHttpServletResponse response =
                send("POST", "/api/auth/register");

        assertEquals(429, response.getStatus());
        assertEquals("600", response.getHeader("Retry-After"));
    }

    @Test
    void doesNotBlockHealthEndpoint() throws Exception {
        for (int i = 0; i < 40; i++) {
            send("POST", "/api/auth/login");
        }

        assertEquals(200,
                send("GET", "/api/health").getStatus());
    }

    @Test
    void doesNotBlockTransactionEndpoint() throws Exception {
        for (int i = 0; i < 40; i++) {
            send("POST", "/api/auth/login");
        }

        assertEquals(200,
                send("POST", "/api/transactions/deposit")
                        .getStatus());
    }

    @Test
    void maintainsIndependentOperationLimits() throws Exception {
        for (int i = 0; i < 30; i++) {
            send("POST", "/api/auth/login");
        }

        assertEquals(429,
                send("POST", "/api/auth/login").getStatus());

        assertEquals(200,
                send("POST", "/api/auth/register").getStatus());
    }
}
