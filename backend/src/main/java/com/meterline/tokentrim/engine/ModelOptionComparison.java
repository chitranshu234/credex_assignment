package com.meterline.tokentrim.engine;

import com.meterline.tokentrim.catalog.ProviderId;
import com.meterline.tokentrim.catalog.QualityTier;
import java.math.BigDecimal;

public record ModelOptionComparison(
        String modelId,
        ProviderId provider,
        String providerDisplayName,
        String displayName,
        QualityTier qualityTier,
        String qualityTierLabel,
        BigDecimal monthlyBaselineCostUsd,
        BigDecimal monthlySavingsVsCurrentUsd,
        int taskBenchmarkScore,
        String tradeoffNote,
        boolean recommended
) {
}
