import { describe, expect, it } from "vitest";
import { FALLBACK_CATALOG } from "../data/fallbackCatalog";
import { parseUsageCsv, SAMPLE_USAGE_CSV } from "./usageCsvImport";

describe("parseUsageCsv", () => {
  it("imports OpenAI-style sample CSV, scales multi-day window to 30 days, and infers cache share", () => {
    const result = parseUsageCsv(SAMPLE_USAGE_CSV, FALLBACK_CATALOG.models);

    expect(result.sourceFormat).toBe("openai");
    expect(result.observedDays).toBe(2);
    expect(result.scaledToMonthly).toBe(true);
    expect(result.lines).toHaveLength(2);

    const gptLine = result.lines.find((l) => l.modelId === "gpt-6.2-sol");
    expect(gptLine).toBeDefined();
    expect(gptLine?.provider).toBe("OPENAI");
    // 19,700 requests across 2 days * (30 / 2) = 295,500 monthly requests
    expect(gptLine?.requestsPerMonth).toBe(295500);
    expect(gptLine?.avgInputTokens).toBe(2800);
    expect(gptLine?.avgOutputTokens).toBe(450);
    expect(gptLine?.repeatedPrefixSharePct).toBe(43);
    expect(gptLine?.inferredFields).toContain("modelId");

    const haikuLine = result.lines.find((l) => l.modelId === "claude-haiku-5-5");
    expect(haikuLine).toBeDefined();
    expect(haikuLine?.taskType).toBe("CLASSIFICATION_EXTRACTION");
  });

  it("handles Anthropic CSV without request counts and respects quoted fields and batch rows", () => {
    const anthropicCsv = [
      'usage_date_utc,model,usage_type,input_tokens_no_cache,cache_read_input_tokens,output_tokens',
      '"2026-12-01","claude-sonnet-4-5","message_batches",600000,300000,150000',
      '"2026-12-02","claude-sonnet-4-5","messages",600000,0,150000'
    ].join("\n");

    const result = parseUsageCsv(anthropicCsv, FALLBACK_CATALOG.models);
    expect(result.sourceFormat).toBe("anthropic");
    expect(result.lines).toHaveLength(1);
    const line = result.lines[0];
    expect(line.modelId).toBe("claude-sonnet-5-5");
    expect(line.inferredFields).toContain("requestsPerMonth");
    expect(line.batchableSharePct).toBe(60);
    expect(line.repeatedPrefixSharePct).toBe(20);
  });

  it("rejects malformed CSVs lacking a model column cleanly", () => {
    expect(() => parseUsageCsv("date,tokens\n2026-12-01,1000", FALLBACK_CATALOG.models)).toThrow(
      /model/i
    );
  });
});
