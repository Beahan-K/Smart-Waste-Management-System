package com.smartwaste.service;

import com.smartwaste.exception.ApiException;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

/** Simple brute-force protection: after 5 failed attempts within 10 minutes, further attempts are blocked. */
@Service
public class LoginAttemptService {
    private static final int MAX_FAILURES = 5;
    private static final long WINDOW_MILLIS = 10 * 60 * 1000L;

    private final ConcurrentHashMap<String, ArrayDeque<Long>> failures = new ConcurrentHashMap<>();

    public void checkAllowed(String key) {
        ArrayDeque<Long> attempts = failures.get(key);
        if (attempts == null) return;
        synchronized (attempts) {
            prune(attempts);
            if (attempts.size() >= MAX_FAILURES) {
                throw new ApiException(429, "Too many failed attempts. Please wait 10 minutes and try again.");
            }
        }
    }

    public void recordFailure(String key) {
        ArrayDeque<Long> attempts = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (attempts) {
            prune(attempts);
            attempts.addLast(System.currentTimeMillis());
        }
    }

    public void clear(String key) {
        failures.remove(key);
    }

    private void prune(ArrayDeque<Long> attempts) {
        long cutoff = System.currentTimeMillis() - WINDOW_MILLIS;
        while (!attempts.isEmpty() && attempts.peekFirst() < cutoff) {
            attempts.pollFirst();
        }
    }
}
