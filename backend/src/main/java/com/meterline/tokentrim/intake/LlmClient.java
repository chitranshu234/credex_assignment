package com.meterline.tokentrim.intake;

import java.math.BigDecimal;

public interface LlmClient {

    record LlmCompletionResult(
            String content,
            BigDecimal estimatedCostUsd
    ) {
    }

    LlmCompletionResult parseWorkloadToJson(String systemPrompt, String userDescription);
}
