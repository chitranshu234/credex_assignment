package com.meterline.tokentrim.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_llm_usage")
public class DailyLlmUsageEntity {

    @Id
    @Column(name = "usage_date", nullable = false)
    private LocalDate usageDate;

    @Column(name = "spent_usd", nullable = false, precision = 10, scale = 6)
    private BigDecimal spentUsd = BigDecimal.ZERO;

    @Column(name = "request_count", nullable = false)
    private int requestCount = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected DailyLlmUsageEntity() {
    }

    public DailyLlmUsageEntity(LocalDate usageDate) {
        this.usageDate = usageDate;
        this.spentUsd = BigDecimal.ZERO;
        this.requestCount = 0;
        this.updatedAt = Instant.now();
    }

    public LocalDate getUsageDate() {
        return usageDate;
    }

    public BigDecimal getSpentUsd() {
        return spentUsd;
    }

    public void setSpentUsd(BigDecimal spentUsd) {
        this.spentUsd = spentUsd;
    }

    public int getRequestCount() {
        return requestCount;
    }

    public void setRequestCount(int requestCount) {
        this.requestCount = requestCount;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
