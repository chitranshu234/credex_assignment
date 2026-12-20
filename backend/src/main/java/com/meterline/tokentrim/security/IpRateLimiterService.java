package com.meterline.tokentrim.security;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * In-memory per-IP sliding-window rate limiter protecting both LLM intake and lead capture endpoints.
 */
@Service
public class IpRateLimiterService {

    private static final Duration WINDOW = Duration.ofHours(1);
    private final Map<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public boolean allowRequest(String bucketKey, int maxRequestsPerHour) {
        return allowRequest(bucketKey, maxRequestsPerHour, Instant.now());
    }

    public boolean allowRequest(String bucketKey, int maxRequestsPerHour, Instant now) {
        if (maxRequestsPerHour <= 0) {
            return false;
        }
        Deque<Instant> timestamps = buckets.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        Instant cutoff = now.minus(WINDOW);

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst().isBefore(cutoff)) {
                timestamps.removeFirst();
            }
            if (timestamps.size() >= maxRequestsPerHour) {
                return false;
            }
            timestamps.addLast(now);
            return true;
        }
    }
}
