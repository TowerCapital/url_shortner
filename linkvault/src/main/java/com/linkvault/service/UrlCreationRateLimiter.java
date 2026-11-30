package com.linkvault.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

@Component
public class UrlCreationRateLimiter {
    private final int limit;
    private final long windowMillis;
    private final Map<String, Window> windows = new HashMap<>();
    private long nextCleanupAt;

    @Autowired
    public UrlCreationRateLimiter(
            @Value("${linkvault.rate-limit.creates-per-minute:60}") int limit) {
        this(limit, 60_000);
    }

    UrlCreationRateLimiter(int limit, long windowMillis) {
        if (limit <= 0 || windowMillis <= 0) {
            throw new IllegalArgumentException("Rate limit and window must be greater than zero");
        }
        this.limit = limit;
        this.windowMillis = windowMillis;
    }

    public synchronized boolean allow(String clientKey) {
        long now = System.currentTimeMillis();
        if (now >= nextCleanupAt) {
            removeExpiredWindows(now);
            nextCleanupAt = now + windowMillis;
        }

        Window window = windows.get(clientKey);
        if (window == null || now - window.startedAt >= windowMillis) {
            windows.put(clientKey, new Window(now, 1));
            return true;
        }
        if (window.count >= limit) return false;
        window.count++;
        return true;
    }

    private void removeExpiredWindows(long now) {
        Iterator<Window> iterator = windows.values().iterator();
        while (iterator.hasNext()) {
            if (now - iterator.next().startedAt >= windowMillis) iterator.remove();
        }
    }

    private static final class Window {
        private final long startedAt;
        private int count;

        private Window(long startedAt, int count) {
            this.startedAt = startedAt;
            this.count = count;
        }
    }
}
