package com.meterline.tokentrim.intake;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ProviderId;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IntakeSchemaValidatorTest {

    private IntakeSchemaValidator validator;

    @BeforeEach
    void setUp() {
        validator = new IntakeSchemaValidator(new ObjectMapper(), new ModelCatalogService());
    }

    @Test
    void validStructuredJsonParsesWithLegacyAliasAndInferredFields() {
        String raw = """
                ```json
                {
                  "lines": [
                    {
                      "label": "Support Bot",
                      "modelId": "gpt-4o",
                      "requestsPerMonth": 40000,
                      "avgInputTokens": 2500,
                      "avgOutputTokens": 450,
                      "taskType": "CHAT",
                      "qualityRequirement": "GOOD_ENOUGH",
                      "repeatedPrefixSharePct": 65,
                      "batchableSharePct": 0,
                      "inferredFields": ["modelId", "avgInputTokens", "avgOutputTokens", "repeatedPrefixSharePct"],
                      "reasoningNote": "Mapped GPT-4-class support bot to gpt-6.2-sol."
                    }
                  ]
                }
                ```
                """;

        List<IntakeLineSuggestion> lines = validator.parseAndValidate(raw);
        assertEquals(1, lines.size());
        IntakeLineSuggestion item = lines.get(0);
        assertEquals("gpt-6.2-sol", item.modelId());
        assertEquals(ProviderId.OPENAI, item.provider());
        assertEquals(TaskType.CHAT, item.taskType());
        assertEquals(QualityRequirement.GOOD_ENOUGH, item.qualityRequirement());
        assertTrue(item.inferredFields().contains("avgInputTokens"));
    }

    @Test
    void malformedOrNonJsonOutputThrowsSchemaValidationException() {
        assertThrows(SchemaValidationException.class,
                () -> validator.parseAndValidate("Sure! Here is your breakdown: $420/month."));
        assertThrows(SchemaValidationException.class,
                () -> validator.parseAndValidate("{\"lines\": []}"));
    }

    @Test
    void outOfRangeTokenCountsOrNegativeRequestsAreRejected() {
        String invalidTokens = """
                {
                  "lines": [
                    {
                      "label": "Bad Line",
                      "modelId": "gpt-6.2-sol",
                      "requestsPerMonth": -5,
                      "avgInputTokens": 1200,
                      "avgOutputTokens": 300,
                      "taskType": "CHAT",
                      "qualityRequirement": "GOOD_ENOUGH",
                      "repeatedPrefixSharePct": 50,
                      "batchableSharePct": 0,
                      "inferredFields": []
                    }
                  ]
                }
                """;
        assertThrows(SchemaValidationException.class, () -> validator.parseAndValidate(invalidTokens));
    }

    @Test
    void unknownOrHallucinatedModelIdIsRejected() {
        String unknownModel = """
                {
                  "lines": [
                    {
                      "label": "Hallucinated",
                      "modelId": "gpt-99-ultra-pro",
                      "requestsPerMonth": 10000,
                      "avgInputTokens": 1000,
                      "avgOutputTokens": 200,
                      "taskType": "CHAT",
                      "qualityRequirement": "GOOD_ENOUGH",
                      "repeatedPrefixSharePct": 20,
                      "batchableSharePct": 0,
                      "inferredFields": ["modelId"]
                    }
                  ]
                }
                """;
        assertThrows(SchemaValidationException.class, () -> validator.parseAndValidate(unknownModel));
    }

    @Test
    void proseWrappedJsonAndStringifiedNumbersResolveCleanly() {
        String wrapped = """
                Sure! Here is the extracted workload breakdown:
                {
                  "lines": [
                    {
                      "label": "Open-Weight Summariser",
                      "modelId": "llama-3.3-70b",
                      "requestsPerMonth": "50,000",
                      "avgInputTokens": "4200",
                      "avgOutputTokens": "600",
                      "taskType": "SUMMARISATION",
                      "qualityRequirement": "GOOD_ENOUGH",
                      "repeatedPrefixSharePct": 20,
                      "batchableSharePct": 80,
                      "inferredFields": ["avgInputTokens", "avgOutputTokens"],
                      "reasoningNote": "Mapped Llama family to hosted open-weight tier."
                    }
                  ]
                }
                Hope that helps!
                """;

        List<IntakeLineSuggestion> lines = validator.parseAndValidate(wrapped);
        assertEquals(1, lines.size());
        assertEquals("meta-models/Muse-Glimmer-30B", lines.get(0).modelId());
        assertEquals(50_000L, lines.get(0).requestsPerMonth());
        assertEquals(4_200, lines.get(0).avgInputTokens());
    }
}
