package com.bankcore.exception;

import com.bankcore.dto.error.ApiErrorResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;

import static org.assertj.core.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {

        handler = new GlobalExceptionHandler();

        request = new MockHttpServletRequest(
                "POST",
                "/api/transactions/deposit"
        );
    }

    private ApiErrorResponse assertResponse(
            ResponseEntity<Object> response,
            int expectedStatus) {

        assertThat(response.getStatusCode().value())
                .isEqualTo(expectedStatus);

        assertThat(response.getBody())
                .isInstanceOf(ApiErrorResponse.class);

        ApiErrorResponse body =
                (ApiErrorResponse) response.getBody();

        assertThat(body.status())
                .isEqualTo(expectedStatus);

        assertThat(body.timestamp()).isNotNull();

        assertThat(body.path())
                .isEqualTo("/api/transactions/deposit");

        assertThat(body.fieldErrors()).isNotNull();

        return body;
    }

    @Test
    void databaseConflictReturns409() {

        var response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException(
                        "Duplicate database record"),
                request
        );

        var body = assertResponse(response, 409);

        assertThat(body.message())
                .isEqualTo(
                    "Request conflicts with existing data"
                );

        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void databaseErrorDoesNotExposeSqlDetails() {

        String sensitiveSql =
                "INSERT INTO users VALUES simulated-secret";

        var response = handler.handleDataIntegrityViolation(
                new DataIntegrityViolationException(
                        sensitiveSql),
                request
        );

        var body = assertResponse(response, 409);

        assertThat(body.toString())
                .doesNotContain(sensitiveSql)
                .doesNotContain("simulated-secret");
    }

    @Test
    void accessDeniedReturns403() {

        var response = handler.handleAccessDenied(
                new AccessDeniedException("Access denied"),
                request
        );

        var body = assertResponse(response, 403);

        assertThat(body.message())
                .isEqualTo(
                    "You do not have permission to access this resource"
                );
    }

    @Test
    void authenticationFailureReturns401() {

        var response = handler.handleAuthentication(
                new BadCredentialsException(
                        "Invalid credentials"),
                request
        );

        var body = assertResponse(response, 401);

        assertThat(body.message())
                .isEqualTo(
                    "Authentication required or invalid credentials"
                );

        assertThat(response.getHeaders()
                .getFirst("WWW-Authenticate"))
                .isEqualTo("Bearer");
    }

    @Test
    void unexpectedExceptionReturns500() {

        var response = handler.handleUnexpectedException(
                new RuntimeException("Unexpected failure"),
                request
        );

        var body = assertResponse(response, 500);

        assertThat(body.message())
                .isEqualTo("An unexpected error occurred");

        assertThat(body.fieldErrors()).isEmpty();
    }

    @Test
    void internalExceptionDoesNotExposeSensitiveDetails() {

        String sensitiveDetails =
                "Database password: simulated-secret";

        var response = handler.handleUnexpectedException(
                new RuntimeException(sensitiveDetails),
                request
        );

        var body = assertResponse(response, 500);

        assertThat(body.toString())
                .doesNotContain(sensitiveDetails)
                .doesNotContain("simulated-secret");
    }

    @Test
    void businessConflictPreservesSafeMessage() {

        var exception = new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Insufficient balance"
        );

        var response = handler.handleExceptionInternal(
                exception,
                null,
                new HttpHeaders(),
                HttpStatus.CONFLICT,
                new ServletWebRequest(request)
        );

        var body = assertResponse(response, 409);

        assertThat(body.message())
                .isEqualTo("Insufficient balance");
    }

    @Test
    void serverErrorReasonIsNotExposed() {

        var exception = new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Internal database simulated-secret"
        );

        var response = handler.handleExceptionInternal(
                exception,
                null,
                new HttpHeaders(),
                HttpStatus.INTERNAL_SERVER_ERROR,
                new ServletWebRequest(request)
        );

        var body = assertResponse(response, 500);

        assertThat(body.message())
                .isEqualTo("An unexpected error occurred");

        assertThat(body.toString())
                .doesNotContain("simulated-secret");
    }
}
