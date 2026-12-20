package com.meterline.tokentrim.engine;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record AuditRequest(
        @NotEmpty(message = "At least one workload line is required")
        @Size(max = 20, message = "At most 20 workload lines are allowed per report")
        List<@Valid WorkloadLineInput> lines
) {
}
