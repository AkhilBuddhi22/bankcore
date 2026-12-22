package com.bankcore.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;

@Component
public class SecurityErrorHandler
        implements AuthenticationEntryPoint, AccessDeniedHandler {

    private final BearerTokenAuthenticationEntryPoint bearerEntryPoint =
            new BearerTokenAuthenticationEntryPoint();

    private final BearerTokenAccessDeniedHandler bearerDeniedHandler =
            new BearerTokenAccessDeniedHandler();

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception)
            throws IOException {

        bearerEntryPoint.commence(request, response, exception);

        if (!response.isCommitted()) {
            response.setHeader("WWW-Authenticate", "Bearer");

            writeError(
                    request,
                    response,
                    HttpStatus.UNAUTHORIZED,
                    "Authentication required or invalid token"
            );
        }
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception)
            throws IOException {

        bearerDeniedHandler.handle(request, response, exception);

        if (!response.isCommitted()) {
            writeError(
                    request,
                    response,
                    HttpStatus.FORBIDDEN,
                    "You do not have permission to access this resource"
            );
        }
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

        String path = escapeJson(request.getRequestURI());

        String body = """
                {
                    "timestamp": "%s",
                    "status": %d,
                    "error": "%s",
                    "message": "%s",
                    "path": "%s",
                    "fieldErrors": {}
                }
                """.formatted(
                    Instant.now(),
                    status.value(),
                    status.getReasonPhrase(),
                    message,
                    path
                );

        response.getWriter().write(body);
    }

    private String escapeJson(String value) {

        StringBuilder result = new StringBuilder();

        for (char ch : value.toCharArray()) {
            switch (ch) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                default -> {
                    if (ch < 32) {
                        result.append(
                                String.format("\\u%04x", (int) ch)
                        );
                    } else {
                        result.append(ch);
                    }
                }
            }
        }

        return result.toString();
    }
}
