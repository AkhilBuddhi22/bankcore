package com.bankcore.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.context.annotation.Profile;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;

@Component
@Profile("cloud")
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private final AuthRateLimiter limiter =
            new AuthRateLimiter(Clock.systemUTC());

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        String path = request.getServletPath();

        if (!"POST".equals(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String operation;

        if ("/api/auth/login".equals(path)) {
            operation = "login";
        } else if ("/api/auth/register".equals(path)) {
            operation = "register";
        } else {
            filterChain.doFilter(request, response);
            return;
        }

        if (limiter.allow(operation)) {
            filterChain.doFilter(request, response);
            return;
        }

        response.setStatus(429);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.setHeader(
                "Retry-After",
                "login".equals(operation) ? "60" : "600"
        );

        response.getWriter().write(
                "{\"timestamp\":\"" + Instant.now()
                + "\",\"status\":429"
                + ",\"error\":\"Too Many Requests\""
                + ",\"message\":\"Too many authentication requests. Please try again later.\""
                + ",\"path\":\"" + path + "\""
                + ",\"fieldErrors\":{}}"
        );
    }
}
