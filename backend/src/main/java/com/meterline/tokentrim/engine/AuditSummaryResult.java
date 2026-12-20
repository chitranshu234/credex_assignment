package com.meterline.tokentrim.engine;

import java.math.BigDecimal;
import java.util.List;

public record AuditSummaryResult(
        BigDecimal totalCurrentMonthlyCostUsd,
        BigDecimal totalOptimizedMonthlyCostUsd,
        BigDecimal totalMeterlineMonthlyCostUsd,
        BigDecimal totalDirectMonthlySavingsUsd,
        BigDecimal totalDirectAnnualSavingsUsd,
        BigDecimal totalMeterlineIncrementalMonthlySavingsUsd,
        BigDecimal totalWithMeterlineMonthlySavingsUsd,
        BigDecimal totalWithMeterlineAnnualSavingsUsd,
        BigDecimal directSavingsPct,
        SavingsTier savingsTier,
        String headlineStatusMessage,
        String leverOrderExplanation,
        String committedCapacityNote,
        LeverBreakdown aggregatedLevers,
        List<LineAuditResult> lineResults
) {
}
