package com.meterline.tokentrim.intake;

import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ModelSpec;
import com.meterline.tokentrim.config.AppProperties;
import com.meterline.tokentrim.security.DailySpendTrackerService;
import com.meterline.tokentrim.security.IpRateLimiterService;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Plain-English workload intake service.
 * Enforces AI kill-switch, per-IP rate limiting, daily USD spend cap (<$5/day),
 * structured JSON schema validation, and graceful fallback to the manual form.
 */
@Service
public class PlainEnglishIntakeService {

    private static final Logger log = LoggerFactory.getLogger(PlainEnglishIntakeService.class);

    private final AppProperties properties;
    private final ModelCatalogService catalog;
    private final LlmClient llmClient;
    private final IntakeSchemaValidator validator;
    private final DailySpendTrackerService spendTracker;
    private final IpRateLimiterService rateLimiter;

    public PlainEnglishIntakeService(
            AppProperties properties,
            ModelCatalogService catalog,
            LlmClient llmClient,
            IntakeSchemaValidator validator,
            DailySpendTrackerService spendTracker,
            IpRateLimiterService rateLimiter
    ) {
        this.properties = properties;
        this.catalog = catalog;
        this.llmClient = llmClient;
        this.validator = validator;
        this.spendTracker = spendTracker;
        this.rateLimiter = rateLimiter;
    }

    public boolean isAiAvailable() {
        AppProperties.AiConfig ai = properties.ai();
        return ai != null && ai.enabled() && ai.apiKey() != null && !ai.apiKey().isBlank();
    }

    public IntakeParseResponse parse(String description, String clientIp) {
        BigDecimal remaining = spendTracker.getRemainingBudgetUsd();

        if (!isAiAvailable()) {
            return new IntakeParseResponse(
                    false,
                    true,
                    "AI intake is currently turned off on this server. Fill in or edit the workload lines manually below.",
                    List.of(),
                    remaining
            );
        }

        int maxPerHour = properties.rateLimit() != null ? properties.rateLimit().aiPerHour() : 15;
        if (!rateLimiter.allowRequest("ai:" + clientIp, maxPerHour)) {
            return new IntakeParseResponse(
                    false,
                    true,
                    "Rate limit reached for AI intake from your IP. Please enter or adjust your workload manually below.",
                    List.of(),
                    remaining
            );
        }

        if (!spendTracker.tryReserveRequestSlot()) {
            return new IntakeParseResponse(
                    false,
                    true,
                    "Daily AI intake safety budget reached. Manual workload entry remains 100% available below.",
                    List.of(),
                    BigDecimal.ZERO
            );
        }

        try {
            String prompt = buildSystemPrompt();
            LlmClient.LlmCompletionResult completion = llmClient.parseWorkloadToJson(prompt, description);
            spendTracker.reconcileActualCost(completion.estimatedCostUsd());

            List<IntakeLineSuggestion> lines = validator.parseAndValidate(completion.content());
            return new IntakeParseResponse(
                    true,
                    false,
                    "Extracted workload lines below. Review and edit any inferred fields before calculating your savings.",
                    lines,
                    spendTracker.getRemainingBudgetUsd()
            );
        } catch (SchemaValidationException ex) {
            log.warn("LLM intake output failed schema validation: {}", ex.getMessage());
            return new IntakeParseResponse(
                    false,
                    true,
                    "AI output did not pass schema validation (" + ex.getMessage() + "). Falling back to manual form.",
                    List.of(),
                    spendTracker.getRemainingBudgetUsd()
            );
        } catch (RuntimeException ex) {
            log.warn("LLM intake call failed, triggering manual fallback: {}", ex.getMessage());
            return new IntakeParseResponse(
                    false,
                    true,
                    "AI intake timed out or failed to respond. Falling back to manual workload entry.",
                    List.of(),
                    spendTracker.getRemainingBudgetUsd()
            );
        }
    }

    public String buildSystemPrompt() {
        String modelIds = catalog.listAllModels().stream()
                .map(ModelSpec::id)
                .collect(Collectors.joining(", "));

        return """
                You are a strict JSON parser that converts plain-English LLM workload descriptions into structured JSON for a deterministic cost calculator.
                Return ONLY valid JSON matching this exact top-level shape:
                {
                  "lines": [
                    {
                      "label": "short descriptive name (<=80 chars)",
                      "modelId": "exact modelId from allowed list",
                      "requestsPerMonth": integer >= 1,
                      "avgInputTokens": integer >= 1,
                      "avgOutputTokens": integer >= 0,
                      "taskType": "CHAT | CLASSIFICATION_EXTRACTION | SUMMARISATION | CODE_GENERATION | RAG_QA | AGENTIC_MULTI_STEP",
                      "qualityRequirement": "MUST_STAY_FRONTIER | GOOD_ENOUGH | CHEAPEST_THAT_WORKS",
                      "repeatedPrefixSharePct": integer 0..100,
                      "batchableSharePct": integer 0..100,
                      "inferredFields": ["list exact field names whose values you estimated instead of reading directly from the user text"],
                      "reasoningNote": "short note explaining key assumptions"
                    }
                  ]
                }

                Allowed modelIds: [%s]

                Rules:
                1. Split distinct workloads mentioned by the user into separate items in "lines".
                2. If the user names a legacy model family (e.g. "GPT-4-class", "GPT-4o"), pick the closest modern equivalent ("gpt-6.2-sol" or "gpt-6.3-astra") and include "modelId" in "inferredFields".
                3. Never calculate costs or recommend cheaper models; only represent what the user is CURRENTLY running.
                4. Always mark estimated token counts, prefix shares, batch shares, or quality tiers in "inferredFields".
                5. Use realistic defaults when omitted: long system prompt -> repeatedPrefixSharePct 55..75; nightly/async job -> batchableSharePct 90..100; live chat -> batchableSharePct 0.
                """.formatted(modelIds);
    }
}
