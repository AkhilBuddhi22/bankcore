package com.bankcore.exception;

import com.bankcore.dto.error.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.stereotype.Component;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;

@Component
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    private final BearerTokenAuthenticationEntryPoint bearerEntryPoint =
            new BearerTokenAuthenticationEntryPoint();

    private final BearerTokenAccessDeniedHandler bearerDeniedHandler =
            new BearerTokenAccessDeniedHandler();

    public SecurityErrorHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException {

        bearerEntryPoint.commence(request, response, exception);

        if (response.isCommitted()) {
            return;
        }

        String challenge = "Bearer";

        if (exception instanceof OAuth2AuthenticationException oauthException) {

            String errorCode =
                    oauthException.getError().getErrorCode();

            if ("invalid_token".equals(errorCode)
                    || "invalid_request".equals(errorCode)) {

                challenge += " error=\"" + errorCode + "\"";
            }
        }

        response.setHeader(
                HttpHeaders.WWW_AUTHENTICATE,
                challenge
        );

        HttpStatus status = HttpStatus.resolve(response.getStatus());

        if (status == null) {
            status = HttpStatus.UNAUTHORIZED;
        }

        String message = status == HttpStatus.BAD_REQUEST
                ? "Invalid authentication request"
                : "Authentication required or invalid token";

        writeError(request, response, status, message);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException {

        bearerDeniedHandler.handle(request, response, exception);

        if (response.isCommitted()) {
            return;
        }

        String challenge = response.getHeader(
                HttpHeaders.WWW_AUTHENTICATE
        );

        if (challenge != null) {

            response.setHeader(
                    HttpHeaders.WWW_AUTHENTICATE,
                    challenge.contains("insufficient_scope")
                            ? "Bearer error=\"insufficient_scope\""
                            : "Bearer"
            );
        }

        writeError(
                request,
                response,
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource"
        );
    }

    private void writeError(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpStatus status,
            String message)
            throws IOException {

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                message,
                request.getRequestURI(),
                Map.of()
        );

        response.getWriter().write(
                objectMapper.writeValueAsString(body)
        );
    }
}
