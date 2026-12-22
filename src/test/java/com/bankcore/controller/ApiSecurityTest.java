package com.bankcore.controller;

import com.bankcore.config.SecurityConfig;
import com.bankcore.exception.SecurityErrorHandler;
import com.bankcore.exception.GlobalExceptionHandler;
import com.bankcore.service.*;
import com.bankcore.dto.transaction.DepositRequest;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;

import org.springframework.data.domain.Page;

import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.BadJwtException;

import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {
        HealthController.class,
        AccountController.class,
        AdminAuditController.class,
        AuthController.class,
        TransactionController.class
})
@Import({
        SecurityConfig.class,
        SecurityErrorHandler.class,
        GlobalExceptionHandler.class
})
class ApiSecurityTest {

    private static final String EMAIL =
            "test@bankcore.example";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private TransactionService transactionService;

    @MockitoBean
    private TransactionAuditService transactionAuditService;

    private String mockToken(String role) {

        String token = "test-" + role.toLowerCase();

        Jwt jwt = Jwt.withTokenValue(token)
                .header("alg", "HS256")
                .subject(EMAIL)
                .claim("role", role)
                .claim("userId", 1L)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        when(jwtDecoder.decode(token)).thenReturn(jwt);

        return "Bearer " + token;
    }

    @Test
    void publicHealthEndpointIsAccessible()
            throws Exception {

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void protectedEndpointRequiresAuthentication()
            throws Exception {

        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        "WWW-Authenticate", "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path")
                        .value("/api/accounts"));

        verifyNoInteractions(accountService);
    }

    @Test
    void invalidBearerTokenIsRejected()
            throws Exception {

        when(jwtDecoder.decode("invalid-token"))
                .thenThrow(new BadJwtException(
                        "Internal signature verification failure"));

        mockMvc.perform(get("/api/accounts")
                .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(
                        "WWW-Authenticate",
                        "Bearer error=\"invalid_token\""))
                .andExpect(jsonPath("$.status").value(401));

        verifyNoInteractions(accountService);
    }

    @Test
    void customerCannotAccessAdminApi()
            throws Exception {

        mockMvc.perform(get("/api/admin/audit-logs")
                .header("Authorization", mockToken("CUSTOMER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        verifyNoInteractions(auditLogService);
    }

    @Test
    void administratorCanAccessAuditApi()
            throws Exception {

        when(auditLogService.getAuditLogs(
                EMAIL, null, null, 0, 20))
                .thenReturn(Page.empty());

        mockMvc.perform(get("/api/admin/audit-logs")
                .header("Authorization", mockToken("ADMIN")))
                .andExpect(status().isOk());

        verify(auditLogService).getAuditLogs(
                EMAIL, null, null, 0, 20);
    }

    @Test
    void customerCanAccessAccounts()
            throws Exception {

        when(accountService.getAccounts(EMAIL))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/accounts")
                .header("Authorization", mockToken("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(accountService).getAccounts(EMAIL);
    }

    @Test
    void invalidRegistrationFieldsAreRejected()
            throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "fullName": "",
                        "email": "invalid-email",
                        "password": "123"
                    }
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.fullName")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.email")
                        .exists())
                .andExpect(jsonPath("$.fieldErrors.password")
                        .exists());

        verifyNoInteractions(authService);
    }

    @Test
    void negativeDepositAmountIsRejected()
            throws Exception {

        mockMvc.perform(post("/api/transactions/deposit")
                .header("Authorization", mockToken("CUSTOMER"))
                .header("Idempotency-Key", "negative-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "accountId": 1,
                        "amount": -100,
                        "description": "Invalid deposit"
                    }
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount")
                        .exists());

        verifyNoInteractions(transactionService);
    }

    @Test
    void malformedJsonIsRejected()
            throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Malformed JSON or invalid request value"));

        verifyNoInteractions(authService);
    }

    @Test
    void missingIdempotencyHeaderIsRejected()
            throws Exception {

        mockMvc.perform(post("/api/transactions/deposit")
                .header("Authorization", mockToken("CUSTOMER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "accountId": 1,
                        "amount": 100
                    }
                    """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(transactionService);
    }

    @Test
    void nonexistentAccountReturns404()
            throws Exception {

        when(accountService.getAccount(EMAIL, 999L))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Account not found"));

        mockMvc.perform(get("/api/accounts/999")
                .header("Authorization", mockToken("CUSTOMER")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Account not found"));
    }

    @Test
    void unsupportedHttpMethodReturns405()
            throws Exception {

        mockMvc.perform(delete("/api/accounts")
                .header("Authorization", mockToken("CUSTOMER")))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405));
    }

    @Test
    void insufficientBalanceReturns409()
            throws Exception {

        when(transactionService.withdraw(
                eq(EMAIL),
                any(com.bankcore.dto.transaction.WithdrawalRequest.class),
                eq("withdraw-test")))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Insufficient balance"));

        mockMvc.perform(post("/api/transactions/withdraw")
                .header("Authorization", mockToken("CUSTOMER"))
                .header("Idempotency-Key", "withdraw-test")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "accountId": 1,
                        "amount": 10000
                    }
                    """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Insufficient balance"));

        verify(transactionAuditService).recordFailure(
                EMAIL, "WITHDRAWAL", 409);
    }

    @Test
    void unsupportedContentTypeReturns415()
            throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.TEXT_PLAIN)
                .content("Invalid content type"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.status").value(415));

        verifyNoInteractions(authService);
    }
}
