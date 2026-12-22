package com.bankcore.exception;

import com.bankcore.dto.error.ApiErrorResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler
        extends ResponseEntityExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        Map<String, String> fieldErrors = new LinkedHashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(
                        error.getField(),
                        error.getDefaultMessage() == null
                                ? "Invalid value"
                                : error.getDefaultMessage()
                )
        );

        return buildResponse(
                status,
                "Request validation failed",
                getPath(request),
                fieldErrors,
                headers
        );
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        return buildResponse(
                status,
                "Malformed JSON or invalid request value",
                getPath(request),
                Map.of(),
                headers
        );
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
            Exception ex,
            Object body,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        String message = defaultMessage(status);

        if (ex instanceof ResponseStatusException responseException
                && !status.is5xxServerError()
                && responseException.getReason() != null) {

            message = responseException.getReason();
        }

        if (status.is5xxServerError()) {
            log.error("Server error: {}", ex.getClass().getSimpleName());
        }

        return buildResponse(
                status,
                message,
                getPath(request),
                Map.of(),
                headers
        );
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolation(
            DataIntegrityViolationException ex,
            HttpServletRequest request) {

        log.warn("Database integrity constraint rejected an operation");

        return buildResponse(
                HttpStatus.CONFLICT,
                "Request conflicts with existing data",
                request.getRequestURI(),
                Map.of(),
                new HttpHeaders()
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request) {

        return buildResponse(
                HttpStatus.FORBIDDEN,
                "You do not have permission to access this resource",
                request.getRequestURI(),
                Map.of(),
                new HttpHeaders()
        );
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request) {

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.WWW_AUTHENTICATE, "Bearer");

        return buildResponse(
                HttpStatus.UNAUTHORIZED,
                "Authentication required or invalid credentials",
                request.getRequestURI(),
                Map.of(),
                headers
        );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(
            Exception ex,
            HttpServletRequest request) {

        log.error(
                "Unexpected application error: {}",
                ex.getClass().getSimpleName()
        );

        return buildResponse(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred",
                request.getRequestURI(),
                Map.of(),
                new HttpHeaders()
        );
    }

    private ResponseEntity<Object> buildResponse(
            HttpStatusCode status,
            String message,
            String path,
            Map<String, String> fieldErrors,
            HttpHeaders headers) {

        HttpStatus resolvedStatus =
                HttpStatus.resolve(status.value());

        String error = resolvedStatus == null
                ? "HTTP Error"
                : resolvedStatus.getReasonPhrase();

        ApiErrorResponse response = new ApiErrorResponse(
                Instant.now(),
                status.value(),
                error,
                message,
                path,
                fieldErrors
        );

        return new ResponseEntity<Object>(
                response,
                headers,
                status
        );
    }

    private String getPath(WebRequest request) {

        if (request instanceof ServletWebRequest servletRequest) {
            return servletRequest.getRequest().getRequestURI();
        }

        return "";
    }

    private String defaultMessage(HttpStatusCode status) {

        return switch (status.value()) {
            case 400 -> "Invalid request";
            case 401 -> "Authentication required";
            case 403 -> "Access denied";
            case 404 -> "Resource not found";
            case 405 -> "HTTP method not supported";
            case 409 -> "Request conflicts with existing data";
            case 415 -> "Unsupported content type";
            case 503 -> "Service temporarily unavailable";
            default -> status.is5xxServerError()
                    ? "An unexpected error occurred"
                    : "Request could not be completed";
        };
    }
}
