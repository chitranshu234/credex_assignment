package com.meterline.tokentrim.intake;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IntakeParseRequest(
        @NotBlank(message = "Workload description is required")
        @Size(max = 2000, message = "Workload description must be 2,000 characters or fewer")
        String description
) {
}
