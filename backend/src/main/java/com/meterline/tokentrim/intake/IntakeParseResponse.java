package com.meterline.tokentrim.intake;

import java.math.BigDecimal;
import java.util.List;

public record IntakeParseResponse(
        boolean aiUsed,
        boolean fallbackUsed,
        String statusMessage,
        List<IntakeLineSuggestion> lines,
        BigDecimal remainingDailyBudgetUsd
) {
}
