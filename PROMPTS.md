# LLM Prompts & Schema (`PlainEnglishIntakeService`)

**Boundary rule**: Plain-English intake is the **only** place in Overspec where an LLM is invoked. All token pricing, model downgrade selection, routing splits, caching math, and batch discounts run in deterministic Java code (`CostEngineService.java`).

## System Prompt (`2026-12-20` baseline)

Defined in `backend/src/main/java/com/meterline/tokentrim/intake/PlainEnglishIntakeService.java`:

```text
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

Allowed modelIds: [gpt-6.3-astra, gpt-6.2-sol, gpt-6.1-terra, gpt-6-luna, claude-fable-5-2, claude-opus-5-5, claude-sonnet-5-5, claude-haiku-5-5, gemini-4-carbon, gemini-4-hydrogen, gemini-3.8-flash, gemini-3.5-flash-lite, gemini-2.5-flash-lite, mistral-large-4, mistral-5-flash, mistral-5-nano, ministral-3-3b, deepseek-v4-pro, deepseek-flash, meta-models/Muse-Spark-Open-816B-A42B, meta-models/Muse-Glimmer-30B, zai-org/GLM-5.3-Flash, Qwen/Qwen3.5-9B]

Rules:
1. Split distinct workloads mentioned by the user into separate items in "lines".
2. If the user names a legacy model family (e.g. "GPT-4-class", "GPT-4o"), pick the closest modern equivalent ("gpt-6.2-sol" or "gpt-6.3-astra") and include "modelId" in "inferredFields".
3. Never calculate costs or recommend cheaper models; only represent what the user is CURRENTLY running.
4. Always mark estimated token counts, prefix shares, batch shares, or quality tiers in "inferredFields".
5. Use realistic defaults when omitted: long system prompt -> repeatedPrefixSharePct 55..75; nightly/async job -> batchableSharePct 90..100; live chat -> batchableSharePct 0.
```

## Deterministic Validation Rules (`IntakeSchemaValidator.java`)

1. Strips optional Markdown code fences (` ```json ... ``` `) before parsing JSON via Jackson `ObjectMapper`.
2. Requires top-level JSON object with non-empty `lines` array (`1..12` items).
3. Resolves `modelId` against `ModelCatalogService` — plus a deterministic legacy alias map (`gpt-4`, `gpt-4o`, `claude-3.5-sonnet`, `gemini-2.5-pro`, etc.) because real users still type "GPT-4-class". Unknown/hallucinated model IDs throw `SchemaValidationException` and trigger manual fallback.
4. Enforces strict numeric ranges: `requestsPerMonth` `[1..500,000,000]`, `avgInputTokens` `[1..1,000,000]`, `avgOutputTokens` `[0..384,000]`, percentages `[0..100]`.
5. Validates `taskType` and `qualityRequirement` against strict Java enums.

## Prompt Design Decisions & Early Iteration Notes

- **Why we prohibit the LLM from recommending cheaper models**: Early design sketches considered having the parser also suggest target models, which blurs deterministic accountability and risks hallucinated pricing. Constraining the LLM purely to extraction of *current* state keeps recommendations 100% auditable.
- **Why `inferredFields` is explicit**: Users who write `"about 40k chats a month, long system prompt"` never specify exact token counts. Requiring the model to list every guessed field drives the `"Inferred"` warning badges in `WorkloadBuilder.tsx` so users inspect guesses before calculating.
- **Validator hardening (`2026-12-21`)**: Early parser tests highlighted two recurring LLM output quirks even under JSON mode: (1) occasional leading/trailing conversational prose around the `{...}` block, and (2) quoted integer strings such as `"50,000"`. `IntakeSchemaValidator.java` now extracts the outermost balanced `{...}` object, normalizes comma-formatted integer strings cleanly, and expands family aliases (`llama-3.3-70b`, `llama-4-maverick`, `deepseek-r1`, `claude-3.7-sonnet`, `gemini-2.0-flash`).
- **Live Gemini API testing (`2026-12-24`)**: Connecting the live Render deployment with a Google AI Studio `AQ.` key surfaced two real integration failures:
  1. Legacy `?key=` URL query parameters reject service-account-bound `AQ.` auth keys with `HTTP 401`, so `HttpLlmClient.java` was updated to pass the key via the `x-goog-api-key` header.
  2. Pointing `LLM_MODEL` at `gemini-2.5-flash` triggered `Gemini request failed: request timed out` at `12,000 ms` due to default internal thinking tokens (and 2.5 Flash deprecation rerouting). Switching the default to `gemini-3.5-flash-lite` (which defaults `thinkingLevel` to `MINIMAL`) and raising `LLM_TIMEOUT_MS` to `25000` resolved timeouts immediately. Live extraction verified accurately across both multi-line examples—assigning selective `"Inferred"` badges (3 inferred fields on explicit-token code assistant input vs. 6 inferred fields when model and tokens were omitted on RAG search summarisation).
