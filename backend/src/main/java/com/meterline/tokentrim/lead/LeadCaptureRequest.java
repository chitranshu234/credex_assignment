package com.meterline.tokentrim.lead;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LeadCaptureRequest(
        @NotBlank(message = "Report slug is required")
        @Size(max = 32)
        String reportSlug,

        @NotBlank(message = "Work email is required")
        @Email(message = "Please enter a valid email address")
        @Size(max = 255)
        String email,

        @Size(max = 200)
        String companyName,

        @Size(max = 120)
        String roleTitle,

        @Size(max = 64)
        String spendBand,

        boolean alertOnly
) {
}
