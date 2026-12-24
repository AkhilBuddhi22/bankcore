package com.bankcore.security;

import java.time.Clock;
import java.util.HashMap;
import java.util.Map;

public final class AuthRateLimiter {

    private final Clock clock;
    private final Map<String, Window> windows = new HashMap<>();

    public AuthRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean allow(String operation) {

        int limit;
        long duration;

        switch (operation) {
            case "login" -> {
                limit = 30;
                duration = 60_000L;
            }
            case "register" -> {
                limit = 15;
                duration = 600_000L;
            }
            default -> {
                return false;
            }
        }

        long now = clock.millis();
        Window window = windows.get(operation);

        if (window == null || now >= window.expiresAt) {
            window = new Window(now + duration);
            windows.put(operation, window);
        }

        if (window.count >= limit) {
            return false;
        }

        window.count++;
        return true;
    }

    private static final class Window {

        private final long expiresAt;
        private int count;

        private Window(long expiresAt) {
            this.expiresAt = expiresAt;
        }
    }
}
