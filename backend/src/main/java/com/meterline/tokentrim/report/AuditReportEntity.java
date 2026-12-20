package com.meterline.tokentrim.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "audit_reports")
public class AuditReportEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "slug", nullable = false, unique = true, length = 32)
    private String slug;

    @Column(name = "input_json", nullable = false, columnDefinition = "TEXT")
    private String inputJson;

    @Column(name = "result_json", nullable = false, columnDefinition = "TEXT")
    private String resultJson;

    @Column(name = "total_current_monthly_usd", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalCurrentMonthlyUsd;

    @Column(name = "total_optimized_monthly_usd", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalOptimizedMonthlyUsd;

    @Column(name = "total_direct_monthly_savings_usd", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalDirectMonthlySavingsUsd;

    @Column(name = "total_annual_savings_usd", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAnnualSavingsUsd;

    @Column(name = "savings_tier", nullable = false, length = 32)
    private String savingsTier;

    @Column(name = "line_count", nullable = false)
    private int lineCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AuditReportEntity() {
    }

    public AuditReportEntity(
            UUID id,
            String slug,
            String inputJson,
            String resultJson,
            BigDecimal totalCurrentMonthlyUsd,
            BigDecimal totalOptimizedMonthlyUsd,
            BigDecimal totalDirectMonthlySavingsUsd,
            BigDecimal totalAnnualSavingsUsd,
            String savingsTier,
            int lineCount,
            Instant createdAt
    ) {
        this.id = id;
        this.slug = slug;
        this.inputJson = inputJson;
        this.resultJson = resultJson;
        this.totalCurrentMonthlyUsd = totalCurrentMonthlyUsd;
        this.totalOptimizedMonthlyUsd = totalOptimizedMonthlyUsd;
        this.totalDirectMonthlySavingsUsd = totalDirectMonthlySavingsUsd;
        this.totalAnnualSavingsUsd = totalAnnualSavingsUsd;
        this.savingsTier = savingsTier;
        this.lineCount = lineCount;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public String getSlug() {
        return slug;
    }

    public String getInputJson() {
        return inputJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public BigDecimal getTotalCurrentMonthlyUsd() {
        return totalCurrentMonthlyUsd;
    }

    public BigDecimal getTotalOptimizedMonthlyUsd() {
        return totalOptimizedMonthlyUsd;
    }

    public BigDecimal getTotalDirectMonthlySavingsUsd() {
        return totalDirectMonthlySavingsUsd;
    }

    public BigDecimal getTotalAnnualSavingsUsd() {
        return totalAnnualSavingsUsd;
    }

    public String getSavingsTier() {
        return savingsTier;
    }

    public int getLineCount() {
        return lineCount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
