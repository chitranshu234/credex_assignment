package com.meterline.tokentrim.report;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.config.AppProperties;
import com.meterline.tokentrim.engine.AuditRequest;
import com.meterline.tokentrim.engine.AuditSummaryResult;
import com.meterline.tokentrim.engine.CostEngineService;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private static final String SLUG_ALPHABET = "abcdefghjkmnpqrstuvwxyz23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuditReportRepository repository;
    private final CostEngineService costEngine;
    private final ObjectMapper objectMapper;
    private final AppProperties properties;

    public ReportService(
            AuditReportRepository repository,
            CostEngineService costEngine,
            ObjectMapper objectMapper,
            AppProperties properties
    ) {
        this.repository = repository;
        this.costEngine = costEngine;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Transactional
    public PublicReportResponse createReport(AuditRequest request) {
        AuditSummaryResult summary = costEngine.evaluate(request);
        String slug = generateUniqueSlug();

        try {
            String inputJson = objectMapper.writeValueAsString(request);
            String resultJson = objectMapper.writeValueAsString(summary);

            AuditReportEntity entity = new AuditReportEntity(
                    UUID.randomUUID(),
                    slug,
                    inputJson,
                    resultJson,
                    summary.totalCurrentMonthlyCostUsd(),
                    summary.totalOptimizedMonthlyCostUsd(),
                    summary.totalDirectMonthlySavingsUsd(),
                    summary.totalDirectAnnualSavingsUsd(),
                    summary.savingsTier().name(),
                    summary.lineResults().size(),
                    Instant.now()
            );
            repository.save(entity);
            return toPublicResponse(entity, request, summary);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize audit report", ex);
        }
    }

    @Transactional(readOnly = true)
    public Optional<PublicReportResponse> getPublicReport(String slug) {
        return repository.findBySlug(slug).map(entity -> {
            try {
                AuditRequest workload = objectMapper.readValue(entity.getInputJson(), AuditRequest.class);
                AuditSummaryResult summary = objectMapper.readValue(entity.getResultJson(), AuditSummaryResult.class);
                return toPublicResponse(entity, workload, summary);
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException("Failed to deserialize audit report " + slug, ex);
            }
        });
    }

    @Transactional(readOnly = true)
    public Optional<AuditReportEntity> findEntityBySlug(String slug) {
        return repository.findBySlug(slug);
    }

    public String buildShareUrl(String slug) {
        return trimTrailingSlash(properties.appBaseUrl()) + "/r/" + slug;
    }

    public String buildOgImageUrl(String slug) {
        return trimTrailingSlash(properties.appBaseUrl()) + "/og/" + slug + ".png";
    }

    private PublicReportResponse toPublicResponse(AuditReportEntity entity, AuditRequest workload, AuditSummaryResult summary) {
        return new PublicReportResponse(
                entity.getSlug(),
                buildShareUrl(entity.getSlug()),
                buildOgImageUrl(entity.getSlug()),
                entity.getCreatedAt(),
                workload,
                summary
        );
    }

    private String generateUniqueSlug() {
        for (int attempt = 0; attempt < 8; attempt++) {
            StringBuilder sb = new StringBuilder(10);
            for (int i = 0; i < 10; i++) {
                sb.append(SLUG_ALPHABET.charAt(RANDOM.nextInt(SLUG_ALPHABET.length())));
            }
            String candidate = sb.toString();
            if (repository.findBySlug(candidate).isEmpty()) {
                return candidate;
            }
        }
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    private static String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:8080";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
