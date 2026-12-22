package com.bankcore.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.server.resource.BearerTokenErrors;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.*;

class SecurityErrorHandlerTest {

    private ObjectMapper objectMapper;
    private SecurityErrorHandler handler;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {

        objectMapper = JsonMapper.builder().build();

        handler = new SecurityErrorHandler(objectMapper);

        request = new MockHttpServletRequest(
                "GET",
                "/api/accounts"
        );

        response = new MockHttpServletResponse();
    }

    @Test
    void missingAuthenticationReturnsUnauthorized()
            throws Exception {

        handler.commence(
                request,
                response,
                new InsufficientAuthenticationException(
                        "Authentication required")
        );

        assertThat(response.getStatus()).isEqualTo(401);

        assertThat(response.getHeader("WWW-Authenticate"))
                .isEqualTo("Bearer");

        assertThat(response.getContentType())
                .startsWith("application/json");
    }

    @Test
    void invalidTokenPreservesBearerErrorCode()
            throws Exception {

        var exception = new OAuth2AuthenticationException(
                BearerTokenErrors.invalidToken(
                        "Token signature verification failed")
        );

        handler.commence(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(401);

        assertThat(response.getHeader("WWW-Authenticate"))
                .isEqualTo("Bearer error=\"invalid_token\"");
    }

    @Test
    void invalidAuthenticationRequestReturnsBadRequest()
            throws Exception {

        var exception = new OAuth2AuthenticationException(
                BearerTokenErrors.invalidRequest(
                        "Invalid authorization request")
        );

        handler.commence(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(400);

        assertThat(response.getHeader("WWW-Authenticate"))
                .isEqualTo("Bearer error=\"invalid_request\"");
    }

    @Test
    void accessDeniedReturnsForbidden()
            throws Exception {

        handler.handle(
                request,
                response,
                new AccessDeniedException("Access denied")
        );

        assertThat(response.getStatus()).isEqualTo(403);

        var body = objectMapper.readTree(
                response.getContentAsString());

        assertThat(body.get("status").asInt())
                .isEqualTo(403);

        assertThat(body.get("message").asText())
                .isEqualTo(
                    "You do not have permission to access this resource"
                );
    }

    @Test
    void authenticationErrorHasStandardResponseStructure()
            throws Exception {

        handler.commence(
                request,
                response,
                new InsufficientAuthenticationException(
                        "Authentication required")
        );

        var body = objectMapper.readTree(
                response.getContentAsString());

        assertThat(body.hasNonNull("timestamp")).isTrue();

        assertThat(body.get("status").asInt())
                .isEqualTo(401);

        assertThat(body.get("error").asText())
                .isEqualTo("Unauthorized");

        assertThat(body.get("message").asText())
                .isEqualTo(
                    "Authentication required or invalid token"
                );

        assertThat(body.get("path").asText())
                .isEqualTo("/api/accounts");

        assertThat(body.get("fieldErrors").isObject())
                .isTrue();

        assertThat(body.get("fieldErrors").size())
                .isZero();
    }

    @Test
    void authenticationErrorDoesNotExposeSensitiveDetails()
            throws Exception {

        String sensitiveDetails =
                "Internal signing key: simulated-secret-value";

        var exception = new OAuth2AuthenticationException(
                BearerTokenErrors.invalidToken(sensitiveDetails)
        );

        handler.commence(request, response, exception);

        assertThat(response.getContentAsString())
                .doesNotContain(sensitiveDetails)
                .doesNotContain("simulated-secret-value");

        assertThat(response.getHeader("WWW-Authenticate"))
                .doesNotContain("simulated-secret-value")
                .doesNotContain("error_description");
    }
}
