package com.meterline.tokentrim.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class IpRateLimiterServiceTest {

    @Test
    void enforcesHourlyCapAndRecoversAfterWindowExpires() {
        IpRateLimiterService limiter = new IpRateLimiterService();
        Instant start = Instant.parse("2026-12-22T10:00:00Z");

        for (int i = 0; i < 15; i++) {
            assertTrue(limiter.allowRequest("ai:203.0.113.10", 15, start.plusSeconds(i)));
        }

        // 16th call within the hour is blocked
        assertFalse(limiter.allowRequest("ai:203.0.113.10", 15, start.plusSeconds(1800)));
        // Different IP remains independent
        assertTrue(limiter.allowRequest("ai:203.0.113.11", 15, start.plusSeconds(1800)));

        // Past the 1-hour sliding window, quota resets cleanly
        assertTrue(limiter.allowRequest("ai:203.0.113.10", 15, start.plusSeconds(3660)));
    }
}
