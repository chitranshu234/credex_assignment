package com.meterline.tokentrim.api;

import com.meterline.tokentrim.intake.IntakeParseRequest;
import com.meterline.tokentrim.intake.IntakeParseResponse;
import com.meterline.tokentrim.intake.PlainEnglishIntakeService;
import com.meterline.tokentrim.security.DailySpendTrackerService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/intake")
public class IntakeController {

    private final PlainEnglishIntakeService intakeService;
    private final DailySpendTrackerService spendTracker;

    public IntakeController(PlainEnglishIntakeService intakeService, DailySpendTrackerService spendTracker) {
        this.intakeService = intakeService;
        this.spendTracker = spendTracker;
    }

    public record IntakeStatusResponse(
            boolean aiAvailable,
            BigDecimal remainingDailyBudgetUsd,
            BigDecimal dailySpendCapUsd
    ) {
    }

    @GetMapping("/status")
    public IntakeStatusResponse status() {
        return new IntakeStatusResponse(
                intakeService.isAiAvailable(),
                spendTracker.getRemainingBudgetUsd(),
                spendTracker.getDailyCapUsd()
        );
    }

    @PostMapping("/parse")
    public IntakeParseResponse parse(
            @Valid @RequestBody IntakeParseRequest request,
            HttpServletRequest servletRequest
    ) {
        String ip = extractClientIp(servletRequest);
        return intakeService.parse(request.description(), ip);
    }

    static String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }
}
