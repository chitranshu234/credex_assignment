package com.meterline.tokentrim.intake;

import com.meterline.tokentrim.catalog.ProviderId;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.util.List;

public record IntakeLineSuggestion(
        String label,
        ProviderId provider,
        String modelId,
        long requestsPerMonth,
        int avgInputTokens,
        int avgOutputTokens,
        TaskType taskType,
        QualityRequirement qualityRequirement,
        int repeatedPrefixSharePct,
        int batchableSharePct,
        List<String> inferredFields,
        String reasoningNote
) {
}
