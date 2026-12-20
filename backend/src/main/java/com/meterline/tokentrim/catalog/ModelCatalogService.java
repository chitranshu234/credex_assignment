package com.meterline.tokentrim.catalog;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Authoritative model pricing and benchmark-grounded capability catalog.
 * Every list rate and caching/batch rule maps directly to PRICING_SOURCES.md
 * and MODEL_TIERS.md (checked 2026-12-20).
 */
@Service
public class ModelCatalogService {

    private static final String OPENAI_URL = "https://developers.openai.com/api/docs/pricing";
    private static final String ANTHROPIC_URL = "https://platform.claude.com/docs/en/about-claude/pricing";
    private static final String GEMINI_URL = "https://aistudio.google.com/docs/pricing";
    private static final String MISTRAL_URL = "https://docs.mistral.ai/inference/pricing";
    private static final String DEEPSEEK_URL = "https://api-docs.deepseek.com/quick_start/pricing/";
    private static final String TOGETHER_URL = "https://docs.together.ai/docs/serverless-models";
    private static final String AA_LEADERBOARD_URL = "https://artificialanalysis.ai/leaderboards/models";

    private final List<ModelSpec> models;
    private final Map<String, ModelSpec> byId;

    public ModelCatalogService() {
        this.models = List.of(
                // === OpenAI (checked 2026-12-20) ===
                new ModelSpec(
                        "gpt-6.3-astra", ProviderId.OPENAI, "GPT-6.3 Astra", QualityTier.FLAGSHIP,
                        bd("8.00"), bd("40.00"), bd("0.40"), bd("10.00"), 1024, true,
                        true, bd("0.50"), "Batch API 50% off (24h window)",
                        1_050_000, 61,
                        scores(95, 96, 95, 97, 95, 96),
                        "Artificial Analysis v5.1 Intelligence Index: 61; top-tier reasoning & coding.",
                        OPENAI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gpt-6.2-sol", ProviderId.OPENAI, "GPT-6.2 Sol", QualityTier.MID_TIER,
                        bd("2.00"), bd("10.00"), bd("0.10"), bd("2.50"), 1024, true,
                        true, bd("0.50"), "Batch API 50% off (24h window)",
                        1_050_000, 54,
                        scores(90, 92, 91, 90, 91, 89),
                        "Artificial Analysis v5.1 Intelligence Index: 54; balanced flagship-adjacent tier.",
                        OPENAI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gpt-6.1-terra", ProviderId.OPENAI, "GPT-6.1 Terra", QualityTier.MID_TIER,
                        bd("1.00"), bd("5.00"), bd("0.05"), bd("1.25"), 1024, true,
                        true, bd("0.50"), "Batch API 50% off (24h window)",
                        1_050_000, 48,
                        scores(86, 89, 87, 84, 87, 82),
                        "Mid-tier production model balancing strong reasoning and visual/text cost.",
                        OPENAI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gpt-6-luna", ProviderId.OPENAI, "GPT-6 Luna", QualityTier.SMALL,
                        bd("0.10"), bd("0.50"), bd("0.01"), bd("0.125"), 1024, true,
                        true, bd("0.50"), "Batch API 50% off (24h window)",
                        1_050_000, 38,
                        scores(80, 86, 81, 74, 80, 70),
                        "High-volume small OpenAI tier optimized for classification, routing, and chat.",
                        OPENAI_URL, AA_LEADERBOARD_URL
                ),

                // === Anthropic (checked 2026-12-20) ===
                new ModelSpec(
                        "claude-fable-5-2", ProviderId.ANTHROPIC, "Claude Fable 5.2", QualityTier.FLAGSHIP,
                        bd("8.00"), bd("40.00"), bd("0.20"), bd("10.00"), 1024, true,
                        true, bd("0.50"), "Message Batches API 50% off",
                        1_000_000, 62,
                        scores(96, 96, 96, 97, 96, 97),
                        "Artificial Analysis v5.1 Intelligence Index: 62 (co-leader); long-horizon agents.",
                        ANTHROPIC_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "claude-opus-5-5", ProviderId.ANTHROPIC, "Claude Opus 5.5", QualityTier.FLAGSHIP,
                        bd("4.00"), bd("20.00"), bd("0.20"), bd("5.00"), 1024, true,
                        true, bd("0.50"), "Message Batches API 50% off",
                        1_000_000, 55,
                        scores(94, 94, 94, 95, 93, 94),
                        "Artificial Analysis v5.1 Intelligence Index: 55; agentic coding & knowledge work.",
                        ANTHROPIC_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "claude-sonnet-5-5", ProviderId.ANTHROPIC, "Claude Sonnet 5.5", QualityTier.MID_TIER,
                        bd("2.00"), bd("10.00"), bd("0.10"), bd("2.50"), 1024, true,
                        true, bd("0.50"), "Message Batches API 50% off",
                        1_000_000, 56,
                        scores(92, 92, 92, 93, 92, 91),
                        "Artificial Analysis v5.1 Intelligence Index: up to 56; speed + intelligence workhorse.",
                        ANTHROPIC_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "claude-haiku-5-5", ProviderId.ANTHROPIC, "Claude Haiku 5.5", QualityTier.SMALL,
                        bd("0.10"), bd("0.50"), bd("0.01"), bd("0.125"), 1024, true,
                        true, bd("0.50"), "Message Batches API 50% off (<=100K prompt rate)",
                        1_000_000, 40,
                        scores(82, 87, 82, 76, 81, 73),
                        "Latency-sensitive Anthropic small model for extraction, routing, and support chat.",
                        ANTHROPIC_URL, AA_LEADERBOARD_URL
                ),

                // === Google Gemini (checked 2026-12-20) ===
                new ModelSpec(
                        "gemini-4-carbon", ProviderId.GOOGLE, "Gemini 4 Carbon", QualityTier.FLAGSHIP,
                        bd("4.00"), bd("20.00"), bd("0.20"), bd("5.00"), 4096, true,
                        true, bd("0.50"), "Gemini Batch API 50% off",
                        1_000_000, 55,
                        scores(93, 94, 94, 95, 95, 94),
                        "Artificial Analysis v5.1 Intelligence Index: 55; deep reasoning and 1M context.",
                        GEMINI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gemini-4-hydrogen", ProviderId.GOOGLE, "Gemini 4 Hydrogen", QualityTier.MID_TIER,
                        bd("1.50"), bd("7.50"), bd("0.075"), bd("1.875"), 4096, true,
                        true, bd("0.50"), "Gemini Batch API 50% off",
                        1_000_000, 50,
                        scores(89, 91, 90, 89, 90, 88),
                        "Everyday coding and agentic Gemini 4 tier with 1M context window.",
                        GEMINI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gemini-3.8-flash", ProviderId.GOOGLE, "Gemini 3.8 Flash", QualityTier.MID_TIER,
                        bd("0.75"), bd("3.75"), bd("0.0375"), bd("0.9375"), 1024, true,
                        true, bd("0.50"), "Gemini Batch API 50% off (introductory rate through Dec 31, 2026)",
                        1_000_000, 46,
                        scores(86, 89, 88, 86, 88, 85),
                        "High-intelligence Flash tier for enterprise agent and coding workloads.",
                        GEMINI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gemini-3.5-flash-lite", ProviderId.GOOGLE, "Gemini 3.5 Flash-Lite", QualityTier.SMALL,
                        bd("0.30"), bd("2.50"), bd("0.03"), bd("0.30"), 1024, true,
                        true, bd("0.50"), "Gemini Batch API 50% off",
                        1_000_000, 35,
                        scores(79, 85, 80, 72, 79, 69),
                        "Cost-efficient Gemini tier for high-volume translation and data processing.",
                        GEMINI_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "gemini-2.5-flash-lite", ProviderId.GOOGLE, "Gemini 2.5 Flash-Lite", QualityTier.SMALL,
                        bd("0.10"), bd("0.40"), bd("0.01"), bd("0.10"), 1024, true,
                        true, bd("0.50"), "Gemini Batch API 50% off",
                        1_000_000, 30,
                        scores(74, 83, 76, 65, 74, 60),
                        "Ultra-low-cost legacy small model for simple classification and tagging.",
                        GEMINI_URL, AA_LEADERBOARD_URL
                ),

                // === Mistral (checked 2026-12-20) ===
                new ModelSpec(
                        "mistral-large-4", ProviderId.MISTRAL, "Mistral Large 4", QualityTier.FLAGSHIP,
                        bd("0.70"), bd("2.10"), bd("0.07"), bd("0.70"), 1024, true,
                        true, bd("0.50"), "Mistral Batch API 50% off",
                        1_000_000, 26,
                        scores(83, 86, 84, 80, 83, 78),
                        "Mistral flagship for enterprise text, coding, and EU-sovereign deployments (AA v5.1 ~25-26).",
                        MISTRAL_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "mistral-5-flash", ProviderId.MISTRAL, "Mistral 5 Flash", QualityTier.MID_TIER,
                        bd("0.21"), bd("0.60"), bd("0.025"), bd("0.21"), 1024, true,
                        true, bd("0.50"), "Mistral Batch API 50% off",
                        256_000, 38,
                        scores(84, 87, 85, 83, 84, 81),
                        "Artificial Analysis v5.1 Intelligence Index: 37-40; open-weight MoE coding/agent balance.",
                        MISTRAL_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "mistral-5-nano", ProviderId.MISTRAL, "Mistral 5 Nano", QualityTier.SMALL,
                        bd("0.105"), bd("0.30"), bd("0.0125"), bd("0.105"), 1024, true,
                        true, bd("0.50"), "Mistral Batch API 50% off",
                        256_000, 36,
                        scores(79, 85, 80, 74, 79, 72),
                        "Artificial Analysis v5.1 Intelligence Index: 36; compact MoE for high-volume reasoning.",
                        MISTRAL_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "ministral-3-3b", ProviderId.MISTRAL, "Ministral 3 (3B)", QualityTier.SMALL,
                        bd("0.10"), bd("0.10"), bd("0.10"), bd("0.10"), 0, false,
                        true, bd("0.50"), "Mistral Batch API 50% off",
                        256_000, 22,
                        scores(68, 79, 70, 58, 66, 52),
                        "Edge-class 3B model for pure extraction/classification with flat $0.10/$0.10 pricing.",
                        MISTRAL_URL, AA_LEADERBOARD_URL
                ),

                // === DeepSeek (checked 2026-12-20) ===
                new ModelSpec(
                        "deepseek-v4-pro", ProviderId.DEEPSEEK, "DeepSeek V4 Pro", QualityTier.FLAGSHIP,
                        bd("1.32"), bd("3.96"), bd("0.044"), bd("1.32"), 1024, true,
                        true, bd("0.50"), "Off-Peak UTC scheduling yields 50% off ($0.66 in / $1.98 out)",
                        1_000_000, 52,
                        scores(90, 92, 91, 91, 90, 89),
                        "DeepSeek flagship reasoning/text model (Peak baseline; 50% discount during off-peak UTC).",
                        DEEPSEEK_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "deepseek-flash", ProviderId.DEEPSEEK, "DeepSeek V4.1 Flash", QualityTier.SMALL,
                        bd("0.30"), bd("1.20"), bd("0.006"), bd("0.30"), 1024, true,
                        true, bd("0.50"), "Off-Peak UTC scheduling yields 50% off ($0.15 in / $0.60 out)",
                        1_000_000, 38,
                        scores(83, 87, 84, 83, 84, 80),
                        "Artificial Analysis v5.1 Intelligence Index: 38; extreme cache-hit efficiency ($0.006/1M).",
                        DEEPSEEK_URL, AA_LEADERBOARD_URL
                ),

                // === Together AI (Open-Weight Hosted Serverless, checked 2026-12-20) ===
                new ModelSpec(
                        "meta-models/Muse-Spark-Open-816B-A42B", ProviderId.TOGETHER, "Meta Muse Spark Open (Together)", QualityTier.FLAGSHIP,
                        bd("1.25"), bd("4.25"), bd("0.15"), bd("1.25"), 1024, true,
                        true, bd("0.50"), "Together Batch Inference API (up to 50% off)",
                        1_048_576, 48,
                        scores(88, 90, 89, 87, 88, 86),
                        "Meta open-weight 816B-A42B MoE flagship hosted serverless on Together AI.",
                        TOGETHER_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "meta-models/Muse-Glimmer-30B", ProviderId.TOGETHER, "Meta Muse Glimmer 30B (Together)", QualityTier.MID_TIER,
                        bd("0.35"), bd("1.50"), bd("0.04"), bd("0.35"), 1024, true,
                        true, bd("0.50"), "Together Batch Inference API (up to 50% off)",
                        131_072, 37,
                        scores(81, 86, 82, 79, 81, 76),
                        "Meta open-weight 30B mid-tier workhorse hosted serverless on Together AI.",
                        TOGETHER_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "zai-org/GLM-5.3-Flash", ProviderId.TOGETHER, "GLM-5.3 Flash (Together)", QualityTier.SMALL,
                        bd("0.15"), bd("0.50"), bd("0.03"), bd("0.15"), 1024, true,
                        true, bd("0.50"), "Together Batch Inference API (up to 50% off)",
                        1_048_575, 34,
                        scores(79, 85, 80, 76, 79, 74),
                        "Low-cost open-weight Flash model with prompt caching on Together AI.",
                        TOGETHER_URL, AA_LEADERBOARD_URL
                ),
                new ModelSpec(
                        "Qwen/Qwen3.5-9B", ProviderId.TOGETHER, "Qwen 3.5 9B (Together)", QualityTier.SMALL,
                        bd("0.17"), bd("0.25"), bd("0.17"), bd("0.17"), 0, false,
                        true, bd("0.50"), "Together Batch Inference API (up to 50% off)",
                        262_144, 30,
                        scores(74, 83, 76, 70, 75, 65),
                        "Ultra-low output cost ($0.25/1M) open-weight 9B model for extraction & short generation.",
                        TOGETHER_URL, AA_LEADERBOARD_URL
                )
        );

        Map<String, ModelSpec> map = new LinkedHashMap<>();
        for (ModelSpec m : models) {
            map.put(m.id(), m);
        }
        this.byId = Map.copyOf(map);
    }

    public List<ModelSpec> listAllModels() {
        return models;
    }

    public Optional<ModelSpec> findById(String modelId) {
        if (modelId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(byId.get(modelId.trim()));
    }

    public List<ModelSpec> findByProvider(ProviderId provider) {
        return models.stream().filter(m -> m.provider() == provider).toList();
    }

    private static BigDecimal bd(String value) {
        return new BigDecimal(value);
    }

    private static Map<TaskType, Integer> scores(
            int chat,
            int classification,
            int summarisation,
            int code,
            int rag,
            int agentic
    ) {
        Map<TaskType, Integer> map = new EnumMap<>(TaskType.class);
        map.put(TaskType.CHAT, chat);
        map.put(TaskType.CLASSIFICATION_EXTRACTION, classification);
        map.put(TaskType.SUMMARISATION, summarisation);
        map.put(TaskType.CODE_GENERATION, code);
        map.put(TaskType.RAG_QA, rag);
        map.put(TaskType.AGENTIC_MULTI_STEP, agentic);
        return Map.copyOf(map);
    }
}
