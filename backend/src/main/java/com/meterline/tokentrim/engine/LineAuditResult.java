package com.meterline.tokentrim.engine;

import com.meterline.tokentrim.catalog.ProviderId;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.math.BigDecimal;
import java.util.List;

public record LineAuditResult(
        String label,
        String currentModelId,
        String currentModelDisplayName,
        ProviderId currentProvider,
        TaskType taskType,
        QualityRequirement qualityRequirement,
        long requestsPerMonth,
        int avgInputTokens,
        int avgOutputTokens,
        BigDecimal currentMonthlyCostUsd,
        BigDecimal optimizedMonthlyCostUsd,
        BigDecimal meterlineMonthlyCostUsd,
        BigDecimal directMonthlySavingsUsd,
        BigDecimal directAnnualSavingsUsd,
        BigDecimal meterlineIncrementalMonthlySavingsUsd,
        BigDecimal totalWithMeterlineMonthlySavingsUsd,
        BigDecimal totalWithMeterlineAnnualSavingsUsd,
        String recommendedModelId,
        String recommendedModelDisplayName,
        ProviderId recommendedProvider,
        String routedSmallModelId,
        String routedSmallModelDisplayName,
        int routingEasySharePct,
        String recommendationReason,
        String routingAssumptionNote,
        LeverBreakdown levers,
        List<ModelOptionComparison> topThreeOptions,
        List<String> optimizationNotes
) {
}
