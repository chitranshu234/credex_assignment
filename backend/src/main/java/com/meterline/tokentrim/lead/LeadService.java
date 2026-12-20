package com.meterline.tokentrim.lead;

import com.meterline.tokentrim.config.AppProperties;
import com.meterline.tokentrim.report.AuditReportEntity;
import com.meterline.tokentrim.report.LeadCaptureEntity;
import com.meterline.tokentrim.report.LeadCaptureRepository;
import com.meterline.tokentrim.report.ReportService;
import com.meterline.tokentrim.security.IpRateLimiterService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class LeadService {

    private static final BigDecimal HIGH_SAVINGS_THRESHOLD = new BigDecimal("1000.00");

    private final ReportService reportService;
    private final LeadCaptureRepository leadRepository;
    private final EmailService emailService;
    private final IpRateLimiterService rateLimiter;
    private final AppProperties properties;

    public LeadService(
            ReportService reportService,
            LeadCaptureRepository leadRepository,
            EmailService emailService,
            IpRateLimiterService rateLimiter,
            AppProperties properties
    ) {
        this.reportService = reportService;
        this.leadRepository = leadRepository;
        this.emailService = emailService;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
    }

    @Transactional
    public LeadCaptureResponse captureLead(LeadCaptureRequest request, String clientIp) {
        int maxPerHour = properties.rateLimit() != null ? properties.rateLimit().leadsPerHour() : 10;
        if (!rateLimiter.allowRequest("lead:" + clientIp, maxPerHour)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many save attempts from this IP. Please try again later.");
        }

        AuditReportEntity report = reportService.findEntityBySlug(request.reportSlug().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));

        String shareUrl = reportService.buildShareUrl(report.getSlug());
        boolean sent = emailService.sendReportLink(
                request.email().trim(),
                shareUrl,
                report.getTotalDirectMonthlySavingsUsd(),
                report.getTotalAnnualSavingsUsd(),
                request.alertOnly()
        );

        LeadCaptureEntity entity = new LeadCaptureEntity(
                UUID.randomUUID(),
                report.getId(),
                request.email().trim(),
                blankToNull(request.companyName()),
                blankToNull(request.roleTitle()),
                blankToNull(request.spendBand()),
                request.alertOnly(),
                sent,
                sha256(clientIp),
                Instant.now()
        );
        leadRepository.save(entity);

        boolean offerCall = report.getTotalDirectMonthlySavingsUsd().compareTo(HIGH_SAVINGS_THRESHOLD) > 0;
        String msg = sent
                ? "Report saved and emailed to " + request.email().trim() + "."
                : "Report saved! Copy your shareable link below (email delivery activates once RESEND_API_KEY is configured).";

        return new LeadCaptureResponse(
                entity.getId(),
                report.getSlug(),
                shareUrl,
                sent,
                offerCall,
                msg
        );
    }

    private static String blankToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }

    private static String sha256(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((input == null ? "unknown" : input).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            return "hash-unavailable";
        }
    }
}
