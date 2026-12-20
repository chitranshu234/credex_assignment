package com.meterline.tokentrim.catalog;

import java.math.BigDecimal;
import java.util.Map;

public record ModelSpec(
        String id,
        ProviderId provider,
        String displayName,
        QualityTier tier,
        BigDecimal inputPer1M,
        BigDecimal outputPer1M,
        BigDecimal cacheReadPer1M,
        BigDecimal cacheWritePer1M,
        int minCacheableTokens,
        boolean supportsCaching,
        boolean supportsBatch,
        BigDecimal batchDiscountRate,
        String batchMechanismNote,
        int contextWindowTokens,
        int intelligenceIndexScore,
        Map<TaskType, Integer> taskScores,
        String benchmarkNotes,
        String pricingUrl,
        String benchmarkUrl
) {
    public int scoreFor(TaskType taskType) {
        return taskScores.getOrDefault(taskType, intelligenceIndexScore);
    }
}
