package com.meterline.tokentrim.lead;

import java.util.UUID;

public record LeadCaptureResponse(
        UUID leadId,
        String reportSlug,
        String shareUrl,
        boolean emailSent,
        boolean meterlineCallOffered,
        String message
) {
}
