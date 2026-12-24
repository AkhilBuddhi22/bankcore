package com.bankcore.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthRateLimiterTest {

    private Clock clock;
    private AuthRateLimiter limiter;

    @BeforeEach
    void setUp() {
        clock = mock(Clock.class);
        when(clock.millis()).thenReturn(0L);
        limiter = new AuthRateLimiter(clock);
    }

    @Test
    void allowsThirtyLoginRequests() {
        for (int i = 0; i < 30; i++) {
            assertTrue(limiter.allow("login"));
        }
    }

    @Test
    void rejectsThirtyFirstLoginRequest() {
        for (int i = 0; i < 30; i++) {
            limiter.allow("login");
        }

        assertFalse(limiter.allow("login"));
    }

    @Test
    void allowsFifteenRegistrationRequests() {
        for (int i = 0; i < 15; i++) {
            assertTrue(limiter.allow("register"));
        }
    }

    @Test
    void rejectsSixteenthRegistrationRequest() {
        for (int i = 0; i < 15; i++) {
            limiter.allow("register");
        }

        assertFalse(limiter.allow("register"));
    }

    @Test
    void resetsLoginWindowAfterOneMinute() {
        for (int i = 0; i < 30; i++) {
            limiter.allow("login");
        }

        when(clock.millis()).thenReturn(59_999L);
        assertFalse(limiter.allow("login"));

        when(clock.millis()).thenReturn(60_000L);
        assertTrue(limiter.allow("login"));
    }

    @Test
    void resetsRegistrationWindowAfterTenMinutes() {
        for (int i = 0; i < 15; i++) {
            limiter.allow("register");
        }

        when(clock.millis()).thenReturn(599_999L);
        assertFalse(limiter.allow("register"));

        when(clock.millis()).thenReturn(600_000L);
        assertTrue(limiter.allow("register"));
    }

    @Test
    void loginAndRegistrationLimitsAreIndependent() {
        for (int i = 0; i < 30; i++) {
            limiter.allow("login");
        }

        assertFalse(limiter.allow("login"));
        assertTrue(limiter.allow("register"));
    }

    @Test
    void rejectsUnknownOperations() {
        assertFalse(limiter.allow("unknown"));
    }

    @Test
    void enforcesLimitDuringConcurrentRequests() {
        AtomicInteger accepted = new AtomicInteger();

        IntStream.range(0, 100)
                .parallel()
                .forEach(i -> {
                    if (limiter.allow("login")) {
                        accepted.incrementAndGet();
                    }
                });

        assertEquals(30, accepted.get());
    }
}
