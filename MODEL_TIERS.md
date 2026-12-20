# Model Quality Tiers by Task Type

Every downgrade and routing recommendation in `CostEngineService.java` is governed by deterministic minimum quality thresholds per `(TaskType, QualityRequirement)`. A model is only eligible if it meets both the tier rule and the task score threshold.

## Primary Benchmark & Documentation Sources
- **Artificial Analysis Intelligence Index v5.1**: https://artificialanalysis.ai/leaderboards/models (checked 2026-12-20)
- **OpenAI Model Docs**: https://developers.openai.com/api/docs/pricing (checked 2026-12-20)
- **Anthropic Claude Model Comparison**: https://platform.claude.com/docs/en/about-claude/pricing (checked 2026-12-20)
- **Google Gemini Model Docs**: https://aistudio.google.com/docs/pricing (checked 2026-12-20)
- **Mistral Models & Docs**: https://docs.mistral.ai/inference/pricing (checked 2026-12-20)
- **DeepSeek V4 API Docs**: https://api-docs.deepseek.com/quick_start/pricing/ (checked 2026-12-20)
- **Together AI Serverless Catalog**: https://docs.together.ai/docs/serverless-models (checked 2026-12-20)

## Observed Benchmark Anchors (Artificial Analysis Intelligence Index v5.1)
| Model | Provider | Catalog Tier | AA v5.1 Score | Source |
| :--- | :--- | :--- | :--- | :--- |
| `claude-fable-5-2` | Anthropic | Flagship | 62 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `gpt-6.3-astra` | OpenAI | Flagship | 61 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `claude-sonnet-5-5` | Anthropic | Mid-tier | 56 (max effort) | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `claude-opus-5-5` | Anthropic | Flagship | 55 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `gemini-4-carbon` | Google | Flagship | 55 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `gpt-6.2-sol` | OpenAI | Mid-tier | 54 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `gemini-4-hydrogen` | Google | Mid-tier | ~50 (xhigh) | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `deepseek-flash` | DeepSeek | Small | 38 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `mistral-5-flash` | Mistral | Mid-tier | 37–40 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `mistral-5-nano` | Mistral | Small | 36 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |
| `mistral-large-4` | Mistral | Flagship | 24–26 | [AA Leaderboard](https://artificialanalysis.ai/leaderboards/models) |

## Task-Type Quality Eligibility Matrix

| Task Type | `MUST_STAY_FRONTIER` (score >= 93 & Flagship) | `GOOD_ENOUGH` | `CHEAPEST_THAT_WORKS` |
| :--- | :--- | :--- | :--- |
| `CODE_GENERATION` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 85 (`claude-sonnet-5-5`, `gpt-6.2-sol`, `gemini-4-hydrogen`, `gemini-3.8-flash`, `deepseek-v4-pro`, `Muse-Spark-Open`) | Score >= 80 (`mistral-5-flash`, `deepseek-flash`, `gemini-3.8-flash`) |
| `AGENTIC_MULTI_STEP` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 85 (`claude-sonnet-5-5`, `gpt-6.2-sol`, `gemini-4-hydrogen`, `gemini-3.8-flash`, `deepseek-v4-pro`, `Muse-Spark-Open`) | Score >= 80 (`mistral-5-flash`, `deepseek-flash`, `gemini-3.8-flash`) |
| `CHAT` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 83 (`mistral-5-flash`, `deepseek-flash`, `gemini-3.8-flash`, `claude-sonnet-5-5`) | Score >= 79 (`gpt-6-luna`, `claude-haiku-5-5`, `mistral-5-nano`, `GLM-5.3-Flash`, `gemini-3.5-flash-lite`) |
| `RAG_QA` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 83 (`mistral-5-flash`, `deepseek-flash`, `gemini-3.8-flash`, `gemini-4-hydrogen`) | Score >= 79 (`gpt-6-luna`, `claude-haiku-5-5`, `mistral-5-nano`, `GLM-5.3-Flash`, `gemini-3.5-flash-lite`) |
| `SUMMARISATION` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 83 (`mistral-5-flash`, `deepseek-flash`, `gemini-3.8-flash`, `mistral-large-4`) | Score >= 79 (`gpt-6-luna`, `claude-haiku-5-5`, `mistral-5-nano`, `GLM-5.3-Flash`, `gemini-3.5-flash-lite`) |
| `CLASSIFICATION_EXTRACTION` | `claude-fable-5-2`, `gpt-6.3-astra`, `claude-opus-5-5`, `gemini-4-carbon` | Score >= 85 (`gpt-6-luna`, `claude-haiku-5-5`, `mistral-5-nano`, `deepseek-flash`, `GLM-5.3-Flash`, `gemini-3.5-flash-lite`) | Score >= 79 (`ministral-3-3b`, `gemini-2.5-flash-lite`, `Qwen3.5-9B`, `gpt-6-luna`, `mistral-5-nano`) |

## Where Engineering Judgment Was Required

1. **Flagship naming vs. benchmark reality (`mistral-large-4`)**: Although Mistral positions `mistral-large-4` as its flagship Large tier, its Artificial Analysis v5.1 score (24–26) trails newer MoE models (`mistral-5-flash` at 37–40) and frontier reasoning models (55–62). Judgment call: exclude `mistral-large-4` from `MUST_STAY_FRONTIER` recommendations so users who explicitly require frontier quality are never silently downgraded onto a weaker benchmark tier.
2. **Code & Agentic safety floor for `"Cheapest that works"`**: Tiny 3B–9B models (`ministral-3-3b`, `Qwen3.5-9B`, `gemini-2.5-flash-lite`) are excluded from `CODE_GENERATION` and `AGENTIC_MULTI_STEP` even under `CHEAPEST_THAT_WORKS` because multi-step tool-calling schemas break steeply below ~35–38 on AA v5.1.
3. **DeepSeek Peak vs. Off-Peak rates**: DeepSeek charges double during weekday Peak UTC windows (01:00–04:00 and 06:00–10:00 UTC) and halves rates off-peak. Judgment call: price baseline synchronous traffic at Peak rates so we never overstate savings for daytime US/APAC traffic, while modeling off-peak scheduling under the async/batch lever.
4. **Smart Routing Split Assumptions**: When a workload uses a non-frontier (`GOOD_ENOUGH` / `CHEAPEST_THAT_WORKS`) non-small model, we assume `50%` easy-request routing for `CLASSIFICATION_EXTRACTION` (high-confidence schema items), `40%` for `CHAT`/`SUMMARISATION`/`RAG_QA` (FAQ/short turns), and `25%` for `CODE_GENERATION`/`AGENTIC_MULTI_STEP` (formatting/linting/routing steps), and `0%` when `MUST_STAY_FRONTIER` is selected.
