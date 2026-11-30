package com.linkvault.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UrlCreationRateLimiterTest {
    @Test
    void limitsCreatesPerClientWithoutBlockingOtherClients() {
        UrlCreationRateLimiter limiter = new UrlCreationRateLimiter(2, 60_000);

        assertTrue(limiter.allow("client-a"));
        assertTrue(limiter.allow("client-a"));
        assertFalse(limiter.allow("client-a"));
        assertTrue(limiter.allow("client-b"));
    }
}
