package com.meterline.tokentrim.report;

import com.meterline.tokentrim.engine.AuditRequest;
import com.meterline.tokentrim.engine.AuditSummaryResult;
import java.time.Instant;

/**
 * Publicly shareable report view. Intentionally omits email, company name, role, and IP metadata.
 */
public record PublicReportResponse(
        String slug,
        String shareUrl,
        String ogImageUrl,
        Instant createdAt,
        AuditRequest workload,
        AuditSummaryResult summary
) {
}
