package com.meterline.tokentrim.lead;

import java.math.BigDecimal;

public interface EmailService {
    boolean sendReportLink(
            String toEmail,
            String shareUrl,
            BigDecimal monthlySavingsUsd,
            BigDecimal annualSavingsUsd,
            boolean alertOnly
    );
}
