package com.meterline.tokentrim.security;

import com.meterline.tokentrim.config.AppProperties;
import com.meterline.tokentrim.report.DailyLlmUsageEntity;
import com.meterline.tokentrim.report.DailyLlmUsageRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Enforces a hard daily USD spend cap on the server LLM key (default $4.50/day < $5/day).
 * Reserves worst-case request cost atomically before outbound calls, then reconciles actuals.
 */
@Service
public class DailySpendTrackerService {

    // Conservative ceiling reservation per intake parse call ($0.02 allows ~225 calls/day within $4.50)
    public static final BigDecimal WORST_CASE_CALL_RESERVE_USD = new BigDecimal("0.020000");

    private final DailyLlmUsageRepository repository;
    private final AppProperties properties;

    public DailySpendTrackerService(DailyLlmUsageRepository repository, AppProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    public BigDecimal getDailyCapUsd() {
        BigDecimal configured = properties.ai() != null && properties.ai().dailySpendCapUsd() != null
                ? properties.ai().dailySpendCapUsd()
                : new BigDecimal("4.50");
        return configured.min(new BigDecimal("4.95"));
    }

    @Transactional
    public synchronized boolean tryReserveRequestSlot() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyLlmUsageEntity usage = repository.findById(today).orElseGet(() -> new DailyLlmUsageEntity(today));
        BigDecimal cap = getDailyCapUsd();

        if (usage.getSpentUsd().add(WORST_CASE_CALL_RESERVE_USD).compareTo(cap) > 0) {
            return false;
        }
        usage.setSpentUsd(usage.getSpentUsd().add(WORST_CASE_CALL_RESERVE_USD));
        usage.setRequestCount(usage.getRequestCount() + 1);
        usage.setUpdatedAt(Instant.now());
        repository.save(usage);
        return true;
    }

    @Transactional
    public synchronized void reconcileActualCost(BigDecimal actualCostUsd) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        DailyLlmUsageEntity usage = repository.findById(today).orElse(null);
        if (usage == null || actualCostUsd == null) {
            return;
        }
        BigDecimal delta = actualCostUsd.subtract(WORST_CASE_CALL_RESERVE_USD);
        BigDecimal adjusted = usage.getSpentUsd().add(delta).max(BigDecimal.ZERO);
        usage.setSpentUsd(adjusted.setScale(6, RoundingMode.HALF_UP));
        usage.setUpdatedAt(Instant.now());
        repository.save(usage);
    }

    @Transactional(readOnly = true)
    public synchronized BigDecimal getRemainingBudgetUsd() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        BigDecimal spent = repository.findById(today)
                .map(DailyLlmUsageEntity::getSpentUsd)
                .orElse(BigDecimal.ZERO);
        return getDailyCapUsd().subtract(spent).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
    }
}
