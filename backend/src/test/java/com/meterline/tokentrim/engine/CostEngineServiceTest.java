package com.meterline.tokentrim.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ModelSpec;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CostEngineServiceTest {

    private ModelCatalogService catalog;
    private CostEngineService engine;

    @BeforeEach
    void setUp() {
        catalog = new ModelCatalogService();
        engine = new CostEngineService(catalog);
    }

    @Test
    void baselineCalculationMatchesPublishedPerTokenRates() {
        // GPT-6.3 Astra: $8.00/1M input, $40.00/1M output
        // 100,000 req * 2,000 in = 200M in ($1,600) + 100,000 * 500 out = 50M out ($2,000) => $3,600.00
        WorkloadLineInput line = new WorkloadLineInput(
                "Support Bot",
                "gpt-6.3-astra",
                100_000,
                2_000,
                500,
                TaskType.CHAT,
                QualityRequirement.MUST_STAY_FRONTIER,
                0,
                0
        );

        LineAuditResult result = engine.evaluateLine(line);
        assertEquals(new BigDecimal("3600.00"), result.currentMonthlyCostUsd());
    }

    @Test
    void leversAreNeverDoubleCountedAndReconcileToBaselineMinusOptimized() {
        // High-cost model + long repeated prefix + partial batchable share
        WorkloadLineInput line = new WorkloadLineInput(
                "Nightly Ticket Tagger",
                "gpt-6.3-astra",
                200_000,
                3_000,
                300,
                TaskType.CLASSIFICATION_EXTRACTION,
                QualityRequirement.CHEAPEST_THAT_WORKS,
                60,
                100
        );

        AuditSummaryResult summary = engine.evaluate(new AuditRequest(List.of(line)));
        LineAuditResult res = summary.lineResults().get(0);
        LeverBreakdown levers = res.levers();

        // Sum of direct levers must equal current - optimized to the exact cent
        BigDecimal sumOfLevers = levers.modelDowngradeSavingsUsd()
                .add(levers.routingSavingsUsd())
                .add(levers.promptCachingSavingsUsd())
                .add(levers.batchPricingSavingsUsd());

        BigDecimal expectedDirect = res.currentMonthlyCostUsd().subtract(res.optimizedMonthlyCostUsd());
        assertEquals(0, sumOfLevers.compareTo(expectedDirect), "Levers sum must exactly equal baseline - optimized");

        // Caching savings must be computed on the downgraded cheap model, NOT on the old $8/1M Astra rate!
        // Naive caching on Astra for 200k * 1800 prefix tokens = 360M tokens * ~$7.50 saved = ~$2,700 (which would exceed the entire optimized cost!)
        assertTrue(levers.promptCachingSavingsUsd().compareTo(new BigDecimal("100.00")) < 0,
                "Caching savings must be computed on post-downgrade model, not old expensive model");
        assertTrue(levers.modelDowngradeSavingsUsd().compareTo(new BigDecimal("5000.00")) > 0);
    }

    @Test
    void mustStayFrontierBlocksSmallModelDowngradeAndRouting() {
        WorkloadLineInput line = new WorkloadLineInput(
                "Flagship Code Agent",
                "claude-opus-5-5",
                20_000,
                4_000,
                1_000,
                TaskType.CODE_GENERATION,
                QualityRequirement.MUST_STAY_FRONTIER,
                0,
                0
        );

        LineAuditResult result = engine.evaluateLine(line);
        ModelSpec rec = catalog.findById(result.recommendedModelId()).orElseThrow();
        assertEquals("FLAGSHIP", rec.tier().name());
        assertEquals(0, result.routingEasySharePct());
        assertEquals(new BigDecimal("0.00"), result.levers().routingSavingsUsd());
    }

    @Test
    void prefixBelowProviderMinimumSkipsPromptCachingWithNote() {
        // Gemini 4 Carbon requires >= 4,096 prefix tokens for implicit context caching.
        // 2,000 input * 50% = 1,000 prefix tokens -> must skip caching.
        WorkloadLineInput line = new WorkloadLineInput(
                "Short Prefix Gemini Job",
                "gemini-4-carbon",
                50_000,
                2_000,
                400,
                TaskType.CODE_GENERATION,
                QualityRequirement.MUST_STAY_FRONTIER,
                50,
                0
        );

        LineAuditResult result = engine.evaluateLine(line);
        assertEquals(new BigDecimal("0.00"), result.levers().promptCachingSavingsUsd());
        assertTrue(result.optimizationNotes().stream().anyMatch(n -> n.contains("4096-token")),
                "Should explain why caching was skipped below 4096 tokens");
    }

    @Test
    void alreadyEfficientStackReturnsHonestUnder50Tier() {
        // Already on ultra-cheap Gemini 2.5 Flash-Lite with tiny volume (~$2.20/mo)
        WorkloadLineInput line = new WorkloadLineInput(
                "Low Volume Classifier",
                "gemini-2.5-flash-lite",
                10_000,
                1_000,
                300,
                TaskType.CLASSIFICATION_EXTRACTION,
                QualityRequirement.CHEAPEST_THAT_WORKS,
                0,
                0
        );

        AuditSummaryResult summary = engine.evaluate(new AuditRequest(List.of(line)));
        assertEquals(SavingsTier.ALREADY_EFFICIENT, summary.savingsTier());
        assertTrue(summary.totalDirectMonthlySavingsUsd().compareTo(new BigDecimal("50.00")) < 0);
        assertTrue(summary.headlineStatusMessage().toLowerCase().contains("already lean"));
    }

    @Test
    void highSavingsWorkloadTriggersMeterlineCommittedCapacityOffer() {
        WorkloadLineInput line = new WorkloadLineInput(
                "Production Support Assistant",
                "gpt-6.3-astra",
                80_000,
                3_500,
                700,
                TaskType.CHAT,
                QualityRequirement.GOOD_ENOUGH,
                60,
                0
        );

        AuditSummaryResult summary = engine.evaluate(new AuditRequest(List.of(line)));
        assertEquals(SavingsTier.HIGH_SAVINGS, summary.savingsTier());
        assertTrue(summary.totalDirectMonthlySavingsUsd().compareTo(new BigDecimal("1000.00")) > 0);
        // Meterline committed capacity = 20% off optimized monthly cost
        BigDecimal expectedMeterlineDiscount = summary.totalOptimizedMonthlyCostUsd()
                .multiply(new BigDecimal("0.20"))
                .setScale(2, java.math.RoundingMode.HALF_UP);
        assertEquals(0, expectedMeterlineDiscount.compareTo(summary.totalMeterlineIncrementalMonthlySavingsUsd()));
    }

    @Test
    void everyLineProducesTopThreeDistinctEligibleOptions() {
        WorkloadLineInput line = new WorkloadLineInput(
                "RAG Knowledge Q&A",
                "claude-sonnet-5-5",
                30_000,
                4_000,
                500,
                TaskType.RAG_QA,
                QualityRequirement.GOOD_ENOUGH,
                40,
                20
        );

        LineAuditResult result = engine.evaluateLine(line);
        assertFalse(result.topThreeOptions().isEmpty());
        assertTrue(result.topThreeOptions().size() <= 3);
        assertTrue(result.topThreeOptions().stream().anyMatch(ModelOptionComparison::recommended));
    }

    @Test
    void haikuLongContextOver100kTriggersFiveXRateAndPrefersFlatRateModel() {
        // 150k input tokens triggers Claude Haiku 5.5's >100k 5x pricing ($0.50/$2.50),
        // so Gemini 2.5 Flash-Lite ($0.10/$0.40, 1M context) must beat it cleanly.
        WorkloadLineInput line = new WorkloadLineInput(
                "Long Document Classifier",
                "claude-haiku-5-5",
                1_000,
                150_000,
                1_000,
                TaskType.CLASSIFICATION_EXTRACTION,
                QualityRequirement.CHEAPEST_THAT_WORKS,
                0,
                0
        );

        LineAuditResult result = engine.evaluateLine(line);
        // 1,000 * 150k = 150M in * $0.50 = $75.00 + 1M out * $2.50 = $2.50 => $77.50 baseline
        assertEquals(new BigDecimal("77.50"), result.currentMonthlyCostUsd());
        assertTrue(result.optimizationNotes().stream().anyMatch(n -> n.contains("100k")));
        assertEquals("ministral-3-3b", result.recommendedModelId());
        assertEquals(new BigDecimal("15.10"), result.optimizedMonthlyCostUsd());
    }

    @Test
    void openAiLongContextOver272kRespectsContextWindowAndLongContextMultiplier() {
        // 300k input + 2k output = 302k tokens -> excludes 256k/131k models like mistral-5-flash / Muse-Glimmer-30B
        WorkloadLineInput line = new WorkloadLineInput(
                "300k Repo Analysis",
                "gpt-6.2-sol",
                1_000,
                300_000,
                2_000,
                TaskType.CODE_GENERATION,
                QualityRequirement.GOOD_ENOUGH,
                0,
                0
        );

        LineAuditResult result = engine.evaluateLine(line);
        // GPT-6.2 Sol >272k: 2x input ($4.00/1M) * 300M = $1,200 + 1.5x output ($15.00/1M) * 2M = $30 => $1,230.00
        assertEquals(new BigDecimal("1230.00"), result.currentMonthlyCostUsd());
        ModelSpec rec = catalog.findById(result.recommendedModelId()).orElseThrow();
        assertTrue(rec.contextWindowTokens() >= 302_000, "Recommended model must fit >302k context");
    }
}
