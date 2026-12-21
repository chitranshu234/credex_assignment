package com.meterline.tokentrim.engine;

import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ModelSpec;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.QualityTier;
import com.meterline.tokentrim.catalog.TaskType;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Service;

/**
 * Deterministic LLM cost optimization engine.
 * Strictly no AI calls live here: all numbers trace to published token prices
 * and benchmark-grounded tier eligibility rules.
 *
 * Waterfall order (strictly non-double-counting):
 *   1. Baseline cost C0 on current model (uncached, synchronous list rates)
 *   2. Model downgrade C0 -> C1 (pick cheapest model meeting task & quality requirement)
 *   3. Smart routing C1 -> C2 (route routine request share to a small model if allowed)
 *   4. Prompt caching C2 -> C3 (applied on the post-downgrade, post-routing model mix)
 *   5. Batch pricing C3 -> C4 (applied on C3 for the async-tolerant request share)
 *   6. Committed capacity (Meterline flat 20% off optimized list spend C4)
 */
@Service
public class CostEngineService {

    private static final BigDecimal ONE_MILLION = new BigDecimal("1000000");
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");
    private static final BigDecimal TWELVE = new BigDecimal("12");
    private static final BigDecimal METERLINE_DISCOUNT = new BigDecimal("0.20");
    private static final BigDecimal HIGH_SAVINGS_THRESHOLD = new BigDecimal("1000.00");
    private static final BigDecimal LOW_SAVINGS_THRESHOLD = new BigDecimal("50.00");
    private static final int HAIKU_LONG_CONTEXT_TOKENS = 100_000;
    private static final int OPENAI_LONG_CONTEXT_TOKENS = 272_000;
    private static final MathContext MC = MathContext.DECIMAL64;

    private record EffectiveRates(
            BigDecimal inputPer1M,
            BigDecimal outputPer1M,
            BigDecimal cacheReadPer1M,
            BigDecimal cacheWritePer1M,
            String cliffNote
    ) {
    }

    private final ModelCatalogService catalog;

    public CostEngineService(ModelCatalogService catalog) {
        this.catalog = catalog;
    }

    public AuditSummaryResult evaluate(AuditRequest request) {
        List<LineAuditResult> lineResults = new ArrayList<>();

        BigDecimal totalC0 = BigDecimal.ZERO;
        BigDecimal totalC4 = BigDecimal.ZERO;
        BigDecimal totalDowngrade = BigDecimal.ZERO;
        BigDecimal totalRouting = BigDecimal.ZERO;
        BigDecimal totalCaching = BigDecimal.ZERO;
        BigDecimal totalBatch = BigDecimal.ZERO;
        BigDecimal totalMeterlineIncremental = BigDecimal.ZERO;

        for (WorkloadLineInput line : request.lines()) {
            LineAuditResult result = evaluateLine(line);
            lineResults.add(result);
            totalC0 = totalC0.add(result.currentMonthlyCostUsd());
            totalC4 = totalC4.add(result.optimizedMonthlyCostUsd());
            totalDowngrade = totalDowngrade.add(result.levers().modelDowngradeSavingsUsd());
            totalRouting = totalRouting.add(result.levers().routingSavingsUsd());
            totalCaching = totalCaching.add(result.levers().promptCachingSavingsUsd());
            totalBatch = totalBatch.add(result.levers().batchPricingSavingsUsd());
            totalMeterlineIncremental = totalMeterlineIncremental.add(result.meterlineIncrementalMonthlySavingsUsd());
        }

        BigDecimal totalDirectSavings = totalC0.subtract(totalC4).max(BigDecimal.ZERO);
        BigDecimal totalDirectAnnual = money(totalDirectSavings.multiply(TWELVE));
        BigDecimal totalMeterlineCost = money(totalC4.subtract(totalMeterlineIncremental).max(BigDecimal.ZERO));
        BigDecimal totalWithMeterlineMonthly = totalC0.subtract(totalMeterlineCost).max(BigDecimal.ZERO);
        BigDecimal totalWithMeterlineAnnual = money(totalWithMeterlineMonthly.multiply(TWELVE));

        BigDecimal savingsPct = totalC0.compareTo(BigDecimal.ZERO) > 0
                ? totalDirectSavings.multiply(ONE_HUNDRED).divide(totalC0, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);

        SavingsTier tier;
        String headlineMessage;
        if (totalDirectSavings.compareTo(HIGH_SAVINGS_THRESHOLD) > 0) {
            tier = SavingsTier.HIGH_SAVINGS;
            headlineMessage = "High optimization headroom detected: direct changes cut your bill immediately, and Meterline committed capacity + automated routing captures an extra 20% off optimized list rates.";
        } else if (totalDirectSavings.compareTo(LOW_SAVINGS_THRESHOLD) < 0) {
            tier = SavingsTier.ALREADY_EFFICIENT;
            headlineMessage = "Your stack is already lean — under $50/mo in direct waste found. Don't add complexity for pennies; sign up for price-drop alerts when providers cut rates on your models.";
        } else {
            tier = SavingsTier.STANDARD;
            headlineMessage = "Clear savings available by right-sizing models and turning on caching or batch APIs without sacrificing required output quality.";
        }

        LeverBreakdown aggregatedLevers = new LeverBreakdown(
                money(totalDowngrade),
                money(totalRouting),
                money(totalCaching),
                money(totalBatch),
                money(totalMeterlineIncremental)
        );

        return new AuditSummaryResult(
                money(totalC0),
                money(totalC4),
                totalMeterlineCost,
                money(totalDirectSavings),
                totalDirectAnnual,
                money(totalMeterlineIncremental),
                money(totalWithMeterlineMonthly),
                totalWithMeterlineAnnual,
                savingsPct,
                tier,
                headlineMessage,
                "Applied sequentially without double-counting: (1) Model Downgrade on baseline -> (2) Smart Routing on remaining non-frontier traffic -> (3) Prompt Caching on the resulting model mix -> (4) Batch API on async traffic.",
                "Meterline Committed Capacity assumes a flat 20% discount off optimized list pricing (reported separately from self-serve levers).",
                aggregatedLevers,
                List.copyOf(lineResults)
        );
    }

    public LineAuditResult evaluateLine(WorkloadLineInput line) {
        ModelSpec current = catalog.findById(line.modelId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown modelId: " + line.modelId()));

        List<String> notes = new ArrayList<>();

        // Stage 0: Baseline cost C0 on current model (uncached, sync list rates incl. long-context tiers)
        EffectiveRates currentRates = effectiveRates(current, line.avgInputTokens());
        if (currentRates.cliffNote() != null) {
            notes.add("Baseline note: " + currentRates.cliffNote());
        }
        BigDecimal c0Raw = monthlyUncachedCost(current, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
        BigDecimal c0 = money(c0Raw);

        // Stage 1: Model downgrade (strictly cheaper eligible model fitting prompt context + quality requirement)
        int requiredContextTokens = line.avgInputTokens() + line.avgOutputTokens();
        List<ModelSpec> eligibleModels = findEligibleModels(line.taskType(), line.qualityRequirement(), requiredContextTokens);
        ModelSpec recommended = eligibleModels.stream()
                .filter(candidate -> monthlyUncachedCost(candidate, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens())
                        .compareTo(c0Raw) < 0)
                .min(Comparator.comparing(candidate -> monthlyUncachedCost(candidate, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens())))
                .orElse(current);

        BigDecimal targetRaw = monthlyUncachedCost(recommended, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
        if (targetRaw.compareTo(c0Raw) >= 0) {
            recommended = current;
            targetRaw = c0Raw;
        }
        EffectiveRates recommendedRates = effectiveRates(recommended, line.avgInputTokens());
        if (!Objects.equals(recommended.id(), current.id()) && recommendedRates.cliffNote() != null) {
            notes.add(recommendedRates.cliffNote());
        }
        BigDecimal c1 = money(targetRaw);
        BigDecimal downgradeSavings = c0.subtract(c1).max(BigDecimal.ZERO);

        // Stage 2: Smart routing C1 -> C2 (never applied if MUST_STAY_FRONTIER or target is already SMALL)
        int easySharePct = computeRoutingEasySharePct(line.taskType(), line.qualityRequirement(), recommended);
        ModelSpec routedSmall = null;
        BigDecimal c2Raw = targetRaw;
        String routingNote;

        if (easySharePct > 0) {
            routedSmall = findCheapestSmallRoutingPartner(line.taskType(), recommended, line.avgInputTokens(), requiredContextTokens);
            if (routedSmall != null) {
                BigDecimal smallCostRaw = monthlyUncachedCost(routedSmall, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
                if (smallCostRaw.compareTo(targetRaw) < 0) {
                    BigDecimal easyFraction = BigDecimal.valueOf(easySharePct).divide(ONE_HUNDRED, MC);
                    BigDecimal mainFraction = BigDecimal.ONE.subtract(easyFraction);
                    c2Raw = targetRaw.multiply(mainFraction, MC).add(smallCostRaw.multiply(easyFraction, MC), MC);
                    routingNote = String.format(
                            "Assumed %d%% easy-request split routed to %s (%s) while %d%% stay on %s.",
                            easySharePct, routedSmall.displayName(), taskRoutingRationale(line.taskType()),
                            100 - easySharePct, recommended.displayName()
                    );
                } else {
                    easySharePct = 0;
                    routedSmall = null;
                    routingNote = "No cheaper small routing partner available below selected model.";
                }
            } else {
                easySharePct = 0;
                routingNote = "No eligible small routing partner meets task minimum score.";
            }
        } else {
            if (line.qualityRequirement() == QualityRequirement.MUST_STAY_FRONTIER) {
                routingNote = "0% routed: 'must stay frontier' quality rule keeps 100% of traffic on frontier models.";
            } else {
                routingNote = "0% routed: target model is already in the small/efficiency tier.";
            }
        }

        BigDecimal c2 = money(c2Raw);
        BigDecimal routingSavings = c1.subtract(c2).max(BigDecimal.ZERO);

        // Stage 3: Prompt caching C2 -> C3 on the POST-DOWNGRADE, POST-ROUTING model mix
        BigDecimal c3Raw = computePostCachingCost(line, recommended, routedSmall, easySharePct, notes);
        // Never allow caching to exceed uncached post-routing cost
        if (c3Raw.compareTo(c2Raw) > 0) {
            c3Raw = c2Raw;
        }
        BigDecimal c3 = money(c3Raw);
        BigDecimal cachingSavings = c2.subtract(c3).max(BigDecimal.ZERO);

        // Stage 4: Batch pricing C3 -> C4 on async-tolerant share of C3
        BigDecimal c4Raw = computePostBatchCost(line, recommended, routedSmall, easySharePct, c3Raw, notes);
        if (c4Raw.compareTo(c3Raw) > 0) {
            c4Raw = c3Raw;
        }
        BigDecimal c4 = money(c4Raw);
        BigDecimal batchSavings = c3.subtract(c4).max(BigDecimal.ZERO);

        // Stage 5: Meterline Committed Capacity (flat 20% off optimized list spend C4)
        BigDecimal meterlineIncremental = money(c4.multiply(METERLINE_DISCOUNT, MC));
        BigDecimal meterlineCost = c4.subtract(meterlineIncremental).max(BigDecimal.ZERO);

        BigDecimal directMonthlySavings = c0.subtract(c4).max(BigDecimal.ZERO);
        BigDecimal directAnnualSavings = money(directMonthlySavings.multiply(TWELVE));
        BigDecimal totalWithMeterlineMonthly = c0.subtract(meterlineCost).max(BigDecimal.ZERO);
        BigDecimal totalWithMeterlineAnnual = money(totalWithMeterlineMonthly.multiply(TWELVE));

        String reason = buildRecommendationReason(current, recommended, downgradeSavings, cachingSavings, batchSavings, routingSavings, line);
        List<ModelOptionComparison> topThree = buildTopThreeOptions(line, current, recommended, eligibleModels, c0Raw);

        return new LineAuditResult(
                line.label(),
                current.id(),
                current.displayName(),
                current.provider(),
                line.taskType(),
                line.qualityRequirement(),
                line.requestsPerMonth(),
                line.avgInputTokens(),
                line.avgOutputTokens(),
                c0,
                c4,
                meterlineCost,
                directMonthlySavings,
                directAnnualSavings,
                meterlineIncremental,
                totalWithMeterlineMonthly,
                totalWithMeterlineAnnual,
                recommended.id(),
                recommended.displayName(),
                recommended.provider(),
                routedSmall != null ? routedSmall.id() : null,
                routedSmall != null ? routedSmall.displayName() : null,
                easySharePct,
                reason,
                routingNote,
                new LeverBreakdown(downgradeSavings, routingSavings, cachingSavings, batchSavings, meterlineIncremental),
                topThree,
                List.copyOf(notes)
        );
    }

    private BigDecimal computePostCachingCost(
            WorkloadLineInput line,
            ModelSpec mainModel,
            ModelSpec smallModel,
            int easySharePct,
            List<String> notes
    ) {
        if (line.repeatedPrefixSharePct() <= 0) {
            BigDecimal mainUncached = monthlyUncachedCost(mainModel, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
            if (smallModel == null || easySharePct <= 0) {
                return mainUncached;
            }
            BigDecimal easyFrac = BigDecimal.valueOf(easySharePct).divide(ONE_HUNDRED, MC);
            BigDecimal smallUncached = monthlyUncachedCost(smallModel, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
            return mainUncached.multiply(BigDecimal.ONE.subtract(easyFrac), MC).add(smallUncached.multiply(easyFrac, MC), MC);
        }

        BigDecimal easyFrac = BigDecimal.valueOf(easySharePct).divide(ONE_HUNDRED, MC);
        BigDecimal mainFrac = BigDecimal.ONE.subtract(easyFrac);

        BigDecimal mainCachedCost = monthlyCostWithCaching(mainModel, line, notes, true);
        if (smallModel == null || easySharePct <= 0) {
            return mainCachedCost;
        }
        BigDecimal smallCachedCost = monthlyCostWithCaching(smallModel, line, notes, false);
        return mainCachedCost.multiply(mainFrac, MC).add(smallCachedCost.multiply(easyFrac, MC), MC);
    }

    private BigDecimal monthlyCostWithCaching(ModelSpec model, WorkloadLineInput line, List<String> notes, boolean emitNote) {
        BigDecimal uncached = monthlyUncachedCost(model, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens());
        int prefixTokens = (int) Math.round(line.avgInputTokens() * (line.repeatedPrefixSharePct() / 100.0));

        if (!model.supportsCaching()) {
            if (emitNote) {
                notes.add(model.displayName() + " does not offer prompt caching; prefix input billed at standard rate.");
            }
            return uncached;
        }

        if (prefixTokens < model.minCacheableTokens()) {
            if (emitNote) {
                notes.add(String.format(
                        "Repeated prefix (~%d tokens) is below %s's %d-token cache threshold; caching savings skipped.",
                        prefixTokens, model.displayName(), model.minCacheableTokens()
                ));
            }
            return uncached;
        }

        EffectiveRates rates = effectiveRates(model, line.avgInputTokens());
        // Conservative effective cache hit ratio: 90% hits / 10% TTL refresh writes at >= 1,000 req/mo;
        // 75% hits / 25% writes below 1,000 req/mo.
        BigDecimal hitRate = line.requestsPerMonth() >= 1000 ? new BigDecimal("0.90") : new BigDecimal("0.75");
        BigDecimal writeRate = BigDecimal.ONE.subtract(hitRate);
        BigDecimal effectivePrefixRate = hitRate.multiply(rates.cacheReadPer1M(), MC)
                .add(writeRate.multiply(rates.cacheWritePer1M(), MC), MC);

        if (effectivePrefixRate.compareTo(rates.inputPer1M()) >= 0) {
            return uncached;
        }

        long uncachedSuffixTokens = Math.max(0, line.avgInputTokens() - prefixTokens);
        BigDecimal requests = BigDecimal.valueOf(line.requestsPerMonth());

        BigDecimal prefixInputCost = requests.multiply(BigDecimal.valueOf(prefixTokens), MC)
                .divide(ONE_MILLION, MC)
                .multiply(effectivePrefixRate, MC);
        BigDecimal suffixInputCost = requests.multiply(BigDecimal.valueOf(uncachedSuffixTokens), MC)
                .divide(ONE_MILLION, MC)
                .multiply(rates.inputPer1M(), MC);
        BigDecimal outputCost = requests.multiply(BigDecimal.valueOf(line.avgOutputTokens()), MC)
                .divide(ONE_MILLION, MC)
                .multiply(rates.outputPer1M(), MC);

        return prefixInputCost.add(suffixInputCost, MC).add(outputCost, MC);
    }

    private BigDecimal computePostBatchCost(
            WorkloadLineInput line,
            ModelSpec mainModel,
            ModelSpec smallModel,
            int easySharePct,
            BigDecimal c3Raw,
            List<String> notes
    ) {
        if (line.batchableSharePct() <= 0) {
            return c3Raw;
        }
        BigDecimal batchFraction = BigDecimal.valueOf(line.batchableSharePct()).divide(ONE_HUNDRED, MC);
        BigDecimal mainDiscount = mainModel.supportsBatch() ? mainModel.batchDiscountRate() : BigDecimal.ZERO;

        BigDecimal weightedDiscount = mainDiscount;
        if (smallModel != null && easySharePct > 0) {
            BigDecimal easyFrac = BigDecimal.valueOf(easySharePct).divide(ONE_HUNDRED, MC);
            BigDecimal smallDiscount = smallModel.supportsBatch() ? smallModel.batchDiscountRate() : BigDecimal.ZERO;
            weightedDiscount = mainDiscount.multiply(BigDecimal.ONE.subtract(easyFrac), MC)
                    .add(smallDiscount.multiply(easyFrac, MC), MC);
        }

        if (weightedDiscount.compareTo(BigDecimal.ZERO) == 0) {
            notes.add("Selected model does not publish an async Batch API discount.");
            return c3Raw;
        }

        if (mainModel.provider().name().equals("DEEPSEEK")) {
            notes.add("DeepSeek async savings assume off-peak UTC scheduling (01:00-04:00 & 06:00-10:00 UTC excluded), which halves token rates.");
        }

        BigDecimal discountFactor = BigDecimal.ONE.subtract(batchFraction.multiply(weightedDiscount, MC), MC);
        return c3Raw.multiply(discountFactor, MC);
    }

    public BigDecimal monthlyUncachedCost(ModelSpec model, long requestsPerMonth, int avgInputTokens, int avgOutputTokens) {
        EffectiveRates rates = effectiveRates(model, avgInputTokens);
        BigDecimal req = BigDecimal.valueOf(requestsPerMonth);
        BigDecimal inCost = req.multiply(BigDecimal.valueOf(avgInputTokens), MC)
                .divide(ONE_MILLION, MC)
                .multiply(rates.inputPer1M(), MC);
        BigDecimal outCost = req.multiply(BigDecimal.valueOf(avgOutputTokens), MC)
                .divide(ONE_MILLION, MC)
                .multiply(rates.outputPer1M(), MC);
        return inCost.add(outCost, MC);
    }

    private EffectiveRates effectiveRates(ModelSpec model, int avgInputTokens) {
        if ("claude-haiku-5-5".equals(model.id()) && avgInputTokens > HAIKU_LONG_CONTEXT_TOKENS) {
            BigDecimal five = new BigDecimal("5");
            return new EffectiveRates(
                    model.inputPer1M().multiply(five, MC),
                    model.outputPer1M().multiply(five, MC),
                    model.cacheReadPer1M().multiply(five, MC),
                    model.cacheWritePer1M().multiply(five, MC),
                    "Claude Haiku 5.5 prompts >100k tokens trigger Anthropic's 5x long-context tier ($0.50/$2.50 per 1M)."
            );
        }
        if (model.provider() == com.meterline.tokentrim.catalog.ProviderId.OPENAI && avgInputTokens > OPENAI_LONG_CONTEXT_TOKENS) {
            BigDecimal two = new BigDecimal("2");
            BigDecimal onePointFive = new BigDecimal("1.5");
            return new EffectiveRates(
                    model.inputPer1M().multiply(two, MC),
                    model.outputPer1M().multiply(onePointFive, MC),
                    model.cacheReadPer1M().multiply(two, MC),
                    model.cacheWritePer1M().multiply(two, MC),
                    model.displayName() + " prompts >272k tokens trigger OpenAI's long-context tier (2x input/cache, 1.5x output)."
            );
        }
        return new EffectiveRates(
                model.inputPer1M(),
                model.outputPer1M(),
                model.cacheReadPer1M(),
                model.cacheWritePer1M(),
                null
        );
    }

    public List<ModelSpec> findEligibleModels(TaskType taskType, QualityRequirement requirement) {
        return findEligibleModels(taskType, requirement, 0);
    }

    public List<ModelSpec> findEligibleModels(TaskType taskType, QualityRequirement requirement, int requiredContextTokens) {
        int threshold = minimumScoreRequired(taskType, requirement);
        return catalog.listAllModels().stream()
                .filter(m -> requirement != QualityRequirement.MUST_STAY_FRONTIER || m.tier() == QualityTier.FLAGSHIP)
                .filter(m -> m.contextWindowTokens() >= requiredContextTokens)
                .filter(m -> m.scoreFor(taskType) >= threshold)
                .toList();
    }

    public int minimumScoreRequired(TaskType taskType, QualityRequirement requirement) {
        return switch (requirement) {
            case MUST_STAY_FRONTIER -> switch (taskType) {
                case CODE_GENERATION, AGENTIC_MULTI_STEP -> 93;
                case CHAT, SUMMARISATION, RAG_QA, CLASSIFICATION_EXTRACTION -> 93;
            };
            case GOOD_ENOUGH -> switch (taskType) {
                case CODE_GENERATION, AGENTIC_MULTI_STEP -> 85;
                case CHAT, SUMMARISATION, RAG_QA -> 83;
                case CLASSIFICATION_EXTRACTION -> 85;
            };
            case CHEAPEST_THAT_WORKS -> switch (taskType) {
                case CODE_GENERATION, AGENTIC_MULTI_STEP -> 80;
                case CHAT, SUMMARISATION, RAG_QA -> 79;
                case CLASSIFICATION_EXTRACTION -> 79;
            };
        };
    }

    private int computeRoutingEasySharePct(TaskType taskType, QualityRequirement requirement, ModelSpec targetModel) {
        if (requirement == QualityRequirement.MUST_STAY_FRONTIER || targetModel.tier() == QualityTier.SMALL) {
            return 0;
        }
        return switch (taskType) {
            case CLASSIFICATION_EXTRACTION -> 50;
            case CHAT, SUMMARISATION, RAG_QA -> 40;
            case CODE_GENERATION, AGENTIC_MULTI_STEP -> 25;
        };
    }

    private ModelSpec findCheapestSmallRoutingPartner(
            TaskType taskType,
            ModelSpec targetModel,
            int avgInputTokens,
            int requiredContextTokens
    ) {
        int minSmallScore = minimumScoreRequired(taskType, QualityRequirement.CHEAPEST_THAT_WORKS);
        return catalog.listAllModels().stream()
                .filter(m -> m.tier() == QualityTier.SMALL)
                .filter(m -> !Objects.equals(m.id(), targetModel.id()))
                .filter(m -> m.contextWindowTokens() >= requiredContextTokens)
                .filter(m -> m.scoreFor(taskType) >= minSmallScore)
                .min(Comparator.comparing(m -> {
                    EffectiveRates r = effectiveRates(m, avgInputTokens);
                    return r.inputPer1M().add(r.outputPer1M());
                }))
                .orElse(null);
    }

    private String taskRoutingRationale(TaskType taskType) {
        return switch (taskType) {
            case CLASSIFICATION_EXTRACTION -> "unambiguous single-label & boilerplate items";
            case CHAT -> "greetings, FAQ lookups & short follow-up turns";
            case SUMMARISATION -> "short documents & single-pass digests";
            case RAG_QA -> "high-similarity single-chunk factual lookups";
            case CODE_GENERATION -> "lint fixes, boilerplate & formatting turns";
            case AGENTIC_MULTI_STEP -> "simple extraction & intermediate tool-parsing steps";
        };
    }

    private String buildRecommendationReason(
            ModelSpec current,
            ModelSpec recommended,
            BigDecimal downgradeSavings,
            BigDecimal cachingSavings,
            BigDecimal batchSavings,
            BigDecimal routingSavings,
            WorkloadLineInput line
    ) {
        if (!Objects.equals(current.id(), recommended.id()) && downgradeSavings.compareTo(BigDecimal.ZERO) > 0) {
            return String.format(
                    "Switch from %s to %s for %s (%s) to cut base token spend while meeting benchmark thresholds.",
                    current.displayName(), recommended.displayName(),
                    line.taskType().getLabel().toLowerCase(),
                    line.qualityRequirement().getLabel().toLowerCase()
            );
        }
        if (cachingSavings.compareTo(batchSavings) >= 0 && cachingSavings.compareTo(BigDecimal.ZERO) > 0) {
            return String.format(
                    "Keep %s and enable prompt caching on the %d%% repeated prefix to cut input costs.",
                    recommended.displayName(), line.repeatedPrefixSharePct()
            );
        }
        if (batchSavings.compareTo(BigDecimal.ZERO) > 0) {
            return String.format(
                    "Keep %s and move the %d%% async-tolerant traffic to Batch API for 50%% lower token rates.",
                    recommended.displayName(), line.batchableSharePct()
            );
        }
        if (routingSavings.compareTo(BigDecimal.ZERO) > 0) {
            return String.format(
                    "Keep %s for complex prompts and route easy turns to a fast small tier.",
                    recommended.displayName()
            );
        }
        return String.format("%s is already cost-optimal for this workload configuration.", current.displayName());
    }

    private List<ModelOptionComparison> buildTopThreeOptions(
            WorkloadLineInput line,
            ModelSpec current,
            ModelSpec recommended,
            List<ModelSpec> eligibleModels,
            BigDecimal c0Raw
    ) {
        List<ModelSpec> pool = new ArrayList<>(eligibleModels);
        if (pool.stream().noneMatch(m -> Objects.equals(m.id(), current.id()))) {
            pool.add(current);
        }

        List<ModelSpec> sorted = pool.stream()
                .sorted(Comparator
                        .comparing((ModelSpec m) -> !Objects.equals(m.id(), recommended.id()))
                        .thenComparing(m -> monthlyUncachedCost(m, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens())))
                .limit(3)
                .toList();

        List<ModelOptionComparison> options = new ArrayList<>();
        for (ModelSpec m : sorted) {
            BigDecimal cost = money(monthlyUncachedCost(m, line.requestsPerMonth(), line.avgInputTokens(), line.avgOutputTokens()));
            BigDecimal delta = money(c0Raw).subtract(cost);
            boolean isRec = Objects.equals(m.id(), recommended.id());
            String tradeoff = Objects.equals(m.id(), current.id())
                    ? "Current baseline model."
                    : m.benchmarkNotes();
            options.add(new ModelOptionComparison(
                    m.id(),
                    m.provider(),
                    m.provider().getDisplayName(),
                    m.displayName(),
                    m.tier(),
                    m.tier().getLabel(),
                    cost,
                    delta,
                    m.scoreFor(line.taskType()),
                    tradeoff,
                    isRec
            ));
        }
        return List.copyOf(options);
    }

    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}
