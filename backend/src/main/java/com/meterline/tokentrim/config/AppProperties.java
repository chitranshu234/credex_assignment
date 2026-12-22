package com.meterline.tokentrim.config;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "tokentrim")
public record AppProperties(
        String appBaseUrl,
        List<String> corsAllowedOrigins,
        AiConfig ai,
        EmailConfig email,
        RateLimitConfig rateLimit
) {
    public record AiConfig(
            boolean enabled,
            String provider,
            String apiKey,
            String model,
            String baseUrl,
            BigDecimal dailySpendCapUsd,
            int maxInputChars,
            int timeoutMs
    ) {
    }

    public record EmailConfig(
            String resendApiKey,
            String fromAddress
    ) {
    }

    public record RateLimitConfig(
            int aiPerHour,
            int leadsPerHour
    ) {
    }
}
