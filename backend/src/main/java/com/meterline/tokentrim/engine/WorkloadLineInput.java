package com.meterline.tokentrim.engine;

import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WorkloadLineInput(
        @NotBlank(message = "Line label is required")
        @Size(max = 120, message = "Label must be 120 characters or fewer")
        String label,

        @NotBlank(message = "Model ID is required")
        String modelId,

        @Min(value = 1, message = "Requests per month must be at least 1")
        @Max(value = 500_000_000, message = "Requests per month exceeds max supported scale")
        long requestsPerMonth,

        @Min(value = 1, message = "Average input tokens must be at least 1")
        @Max(value = 1_000_000, message = "Average input tokens exceeds 1M context window")
        int avgInputTokens,

        @Min(value = 0, message = "Average output tokens cannot be negative")
        @Max(value = 384_000, message = "Average output tokens exceeds model output limits")
        int avgOutputTokens,

        @NotNull(message = "Task type is required")
        TaskType taskType,

        @NotNull(message = "Quality requirement is required")
        QualityRequirement qualityRequirement,

        @Min(value = 0, message = "Repeated prefix share must be 0-100%")
        @Max(value = 100, message = "Repeated prefix share must be 0-100%")
        int repeatedPrefixSharePct,

        @Min(value = 0, message = "Batchable share must be 0-100%")
        @Max(value = 100, message = "Batchable share must be 0-100%")
        int batchableSharePct
) {
}
