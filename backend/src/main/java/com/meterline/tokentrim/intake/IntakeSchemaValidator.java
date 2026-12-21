package com.meterline.tokentrim.intake;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ModelSpec;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Deterministic schema validator for structured LLM intake JSON output.
 * Ensures malformed, out-of-range, or hallucinated model entries never reach the cost engine.
 */
@Component
public class IntakeSchemaValidator {

    private static final Set<String> ALLOWED_INFERRED_FIELD_NAMES = Set.of(
            "label", "modelId", "requestsPerMonth", "avgInputTokens", "avgOutputTokens",
            "taskType", "qualityRequirement", "repeatedPrefixSharePct", "batchableSharePct"
    );

    // Maps well-known legacy or open-weight family names users write in plain English
    // to their current verified catalog equivalents.
    private static final Map<String, String> LEGACY_MODEL_ALIASES = Map.ofEntries(
            Map.entry("gpt-4", "gpt-6.2-sol"),
            Map.entry("gpt-4-class", "gpt-6.2-sol"),
            Map.entry("gpt-4o", "gpt-6.2-sol"),
            Map.entry("gpt-4-turbo", "gpt-6.3-astra"),
            Map.entry("gpt-4.1", "gpt-6.2-sol"),
            Map.entry("gpt-5", "gpt-6.2-sol"),
            Map.entry("gpt-4o-mini", "gpt-6-luna"),
            Map.entry("gpt-4.1-mini", "gpt-6-luna"),
            Map.entry("claude-3.5-sonnet", "claude-sonnet-5-5"),
            Map.entry("claude-3.7-sonnet", "claude-sonnet-5-5"),
            Map.entry("claude-3-7-sonnet", "claude-sonnet-5-5"),
            Map.entry("claude-sonnet-4", "claude-sonnet-5-5"),
            Map.entry("claude-4-sonnet", "claude-sonnet-5-5"),
            Map.entry("claude-opus-4", "claude-opus-5-5"),
            Map.entry("claude-3.5-haiku", "claude-haiku-5-5"),
            Map.entry("claude-haiku-4.5", "claude-haiku-5-5"),
            Map.entry("gemini-1.5-pro", "gemini-4-carbon"),
            Map.entry("gemini-2.5-pro", "gemini-4-carbon"),
            Map.entry("gemini-3.1-pro", "gemini-4-carbon"),
            Map.entry("gemini-2.0-flash", "gemini-3.8-flash"),
            Map.entry("gemini-2.5-flash", "gemini-3.8-flash"),
            Map.entry("gemini-3-flash", "gemini-3.8-flash"),
            Map.entry("deepseek-chat", "deepseek-flash"),
            Map.entry("deepseek-v3", "deepseek-flash"),
            Map.entry("deepseek-reasoner", "deepseek-v4-pro"),
            Map.entry("deepseek-r1", "deepseek-v4-pro"),
            Map.entry("mistral-small", "mistral-5-flash"),
            Map.entry("llama-3.3-70b", "meta-models/Muse-Glimmer-30B"),
            Map.entry("llama-4-maverick", "meta-models/Muse-Spark-Open-816B-A42B")
    );

    private final ObjectMapper objectMapper;
    private final ModelCatalogService catalog;

    public IntakeSchemaValidator(ObjectMapper objectMapper, ModelCatalogService catalog) {
        this.objectMapper = objectMapper;
        this.catalog = catalog;
    }

    public List<IntakeLineSuggestion> parseAndValidate(String rawResponse) {
        if (rawResponse == null || rawResponse.isBlank()) {
            throw new SchemaValidationException("LLM returned an empty response.");
        }

        String cleaned = extractJsonObject(stripCodeFences(rawResponse.trim()));
        JsonNode root;
        try {
            root = objectMapper.readTree(cleaned);
        } catch (JsonProcessingException ex) {
            throw new SchemaValidationException("LLM output is not valid JSON.", ex);
        }

        if (!root.isObject() || !root.has("lines") || !root.get("lines").isArray()) {
            throw new SchemaValidationException("JSON must be an object containing a 'lines' array.");
        }

        JsonNode linesNode = root.get("lines");
        if (linesNode.isEmpty() || linesNode.size() > 12) {
            throw new SchemaValidationException("'lines' must contain between 1 and 12 workload items.");
        }

        List<IntakeLineSuggestion> validated = new ArrayList<>();
        for (int i = 0; i < linesNode.size(); i++) {
            validated.add(validateLine(linesNode.get(i), i));
        }
        return List.copyOf(validated);
    }

    private IntakeLineSuggestion validateLine(JsonNode node, int index) {
        if (!node.isObject()) {
            throw new SchemaValidationException("Line " + index + " must be a JSON object.");
        }

        String label = requireNonBlankText(node, "label", index, 120);
        String rawModelId = requireNonBlankText(node, "modelId", index, 100);
        ModelSpec model = resolveModel(rawModelId, index);

        long requestsPerMonth = requireLongInRange(node, "requestsPerMonth", index, 1L, 500_000_000L);
        int avgInputTokens = requireIntInRange(node, "avgInputTokens", index, 1, 1_000_000);
        int avgOutputTokens = requireIntInRange(node, "avgOutputTokens", index, 0, 384_000);
        TaskType taskType = requireEnum(node, "taskType", TaskType.class, index);
        QualityRequirement qualityReq = requireEnum(node, "qualityRequirement", QualityRequirement.class, index);
        int repeatedPrefixSharePct = requireIntInRange(node, "repeatedPrefixSharePct", index, 0, 100);
        int batchableSharePct = requireIntInRange(node, "batchableSharePct", index, 0, 100);

        List<String> inferredFields = validateInferredFields(node.get("inferredFields"), index);
        String reasoningNote = node.has("reasoningNote") && node.get("reasoningNote").isTextual()
                ? node.get("reasoningNote").asText().trim()
                : "";
        if (reasoningNote.length() > 280) {
            reasoningNote = reasoningNote.substring(0, 280);
        }

        return new IntakeLineSuggestion(
                label,
                model.provider(),
                model.id(),
                requestsPerMonth,
                avgInputTokens,
                avgOutputTokens,
                taskType,
                qualityReq,
                repeatedPrefixSharePct,
                batchableSharePct,
                inferredFields,
                reasoningNote
        );
    }

    private ModelSpec resolveModel(String rawModelId, int index) {
        return catalog.findById(rawModelId)
                .or(() -> {
                    String mapped = LEGACY_MODEL_ALIASES.get(rawModelId.trim().toLowerCase(Locale.ROOT));
                    return mapped != null ? catalog.findById(mapped) : java.util.Optional.empty();
                })
                .orElseThrow(() -> new SchemaValidationException(
                        "Line " + index + " references unsupported modelId '" + rawModelId + "'."
                ));
    }

    private List<String> validateInferredFields(JsonNode node, int index) {
        if (node == null || node.isNull()) {
            return List.of();
        }
        if (!node.isArray()) {
            throw new SchemaValidationException("Line " + index + " inferredFields must be an array.");
        }
        Set<String> valid = new LinkedHashSet<>();
        for (JsonNode item : node) {
            if (!item.isTextual()) {
                throw new SchemaValidationException("Line " + index + " inferredFields must contain strings.");
            }
            String field = item.asText().trim();
            if (ALLOWED_INFERRED_FIELD_NAMES.contains(field)) {
                valid.add(field);
            }
        }
        return List.copyOf(valid);
    }

    private String requireNonBlankText(JsonNode node, String field, int index, int maxLen) {
        if (!node.has(field) || !node.get(field).isTextual()) {
            throw new SchemaValidationException("Line " + index + " missing string field '" + field + "'.");
        }
        String value = node.get(field).asText().trim();
        if (value.isEmpty() || value.length() > maxLen) {
            throw new SchemaValidationException("Line " + index + " field '" + field + "' length out of bounds.");
        }
        return value;
    }

    private long requireLongInRange(JsonNode node, String field, int index, long min, long max) {
        if (!node.has(field)) {
            throw new SchemaValidationException("Line " + index + " missing numeric field '" + field + "'.");
        }
        long value = parseWholeNumber(node.get(field), field, index);
        if (value < min || value > max) {
            throw new SchemaValidationException("Line " + index + " field '" + field + "' out of range [" + min + ", " + max + "].");
        }
        return value;
    }

    private int requireIntInRange(JsonNode node, String field, int index, int min, int max) {
        long value = requireLongInRange(node, field, index, min, max);
        return (int) value;
    }

    private static long parseWholeNumber(JsonNode valNode, String field, int index) {
        if (valNode.isNumber()) {
            return valNode.asLong();
        }
        if (valNode.isTextual()) {
            String normalized = valNode.asText().trim().replace(",", "").replace("_", "");
            if (normalized.matches("-?\\d+")) {
                try {
                    return Long.parseLong(normalized);
                } catch (NumberFormatException ignored) {
                    // fall through to validation error
                }
            }
        }
        throw new SchemaValidationException("Line " + index + " field '" + field + "' must be an integer.");
    }

    private <E extends Enum<E>> E requireEnum(JsonNode node, String field, Class<E> enumType, int index) {
        String raw = requireNonBlankText(node, field, index, 64).toUpperCase(Locale.ROOT);
        try {
            return Enum.valueOf(enumType, raw);
        } catch (IllegalArgumentException ex) {
            throw new SchemaValidationException("Line " + index + " invalid " + field + ": '" + raw + "'.");
        }
    }

    private static String stripCodeFences(String text) {
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return text.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return text;
    }

    private static String extractJsonObject(String text) {
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return text.substring(start, end + 1);
        }
        return text;
    }
}
