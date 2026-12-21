# Official LLM Pricing Sources

Every list rate, cache write/read rate, and batch discount in `ModelCatalogService.java` was verified directly against official provider pricing pages on **2026-12-20**.

## OpenAI
- `gpt-6.3-astra`: input $8.00 / output $40.00 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- Prompt caching (`gpt-6.3-astra`): write (30m) $10.00 / read $0.40 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- `gpt-6.2-sol`: input $2.00 / output $10.00 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- Prompt caching (`gpt-6.2-sol`): write (30m) $2.50 / read $0.10 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- `gpt-6.1-terra`: input $1.00 / output $5.00 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- Prompt caching (`gpt-6.1-terra`): write (30m) $1.25 / read $0.05 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- `gpt-6-luna`: input $0.10 / output $0.50 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- Prompt caching (`gpt-6-luna`): write (30m) $0.125 / read $0.01 per 1M tokens — https://developers.openai.com/api/docs/pricing — checked 2026-12-20
- Batch API: 50% off standard input, output, and cached rates (24-hour completion window, short-context tier < 272K tokens; prompts > 272K input tokens use 2x input/cache and 1.5x output rates) — https://developers.openai.com/api/docs/pricing — checked 2026-12-20

## Anthropic
- `claude-fable-5-2`: input $8.00 / output $40.00 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- Prompt caching (`claude-fable-5-2`): write (5m) $10.00 / read $0.20 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- `claude-opus-5-5`: input $4.00 / output $20.00 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- Prompt caching (`claude-opus-5-5`): write (5m) $5.00 / read $0.20 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- `claude-sonnet-5-5`: input $2.00 / output $10.00 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- Prompt caching (`claude-sonnet-5-5`): write (5m) $2.50 / read $0.10 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- `claude-haiku-5-5` (prompts <= 100K tokens): input $0.10 / output $0.50 per 1M tokens (> 100K tokens: $0.50 / $2.50 input/output, $0.05 cache read) — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- Prompt caching (`claude-haiku-5-5`): write (5m) $0.125 / read $0.01 per 1M tokens — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20
- Message Batches API: flat 50% discount on standard token rates; stacks with prompt caching — https://platform.claude.com/docs/en/about-claude/pricing — checked 2026-12-20

## Google Gemini
- `gemini-4-carbon`: input $4.00 / output $20.00 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Context caching (`gemini-4-carbon`, implicit >= 4,096 tokens): write 1.25x ($5.00) / read $0.20 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- `gemini-4-hydrogen`: input $1.50 / output $7.50 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Context caching (`gemini-4-hydrogen`, implicit >= 4,096 tokens): write 1.25x ($1.875) / read $0.075 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- `gemini-3.8-flash` (introductory rate through 2026-12-31; $1.50/$7.50 starting 2027-01-01): input $0.75 / output $3.75 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Context caching (`gemini-3.8-flash`): write $0.9375 / read $0.0375 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- `gemini-3.5-flash-lite`: input $0.30 / output $2.50 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Context caching (`gemini-3.5-flash-lite`): write $0.30 / read $0.03 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- `gemini-2.5-flash-lite`: input $0.10 / output $0.40 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Context caching (`gemini-2.5-flash-lite`): write $0.10 / read $0.01 per 1M tokens — https://aistudio.google.com/docs/pricing — checked 2026-12-20
- Batch API: 50% cost reduction on paid tier rates — https://aistudio.google.com/docs/pricing — checked 2026-12-20

## Mistral
- `mistral-large-4`: input $0.70 / output $2.10 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- Prompt caching (`mistral-large-4`): write $0.70 / read $0.07 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- `mistral-5-flash`: input $0.21 / output $0.60 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- Prompt caching (`mistral-5-flash`): write $0.21 / read $0.025 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- `mistral-5-nano`: input $0.105 / output $0.30 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- Prompt caching (`mistral-5-nano`): write $0.105 / read $0.0125 per 1M tokens — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- `ministral-3-3b`: input $0.10 / output $0.10 per 1M tokens (no prompt caching) — https://docs.mistral.ai/inference/pricing — checked 2026-12-20
- Batch Processing: 50% discount on standard list pricing — https://docs.mistral.ai/capabilities/batch/ — checked 2026-12-20

## DeepSeek
- `deepseek-v4-pro` (Peak standard baseline): input $1.32 / output $3.96 per 1M tokens — https://api-docs.deepseek.com/quick_start/pricing/ — checked 2026-12-20
- Prompt caching (`deepseek-v4-pro`, Peak): cache miss $1.32 / cache hit $0.044 per 1M tokens — https://api-docs.deepseek.com/quick_start/pricing/ — checked 2026-12-20
- `deepseek-flash` (`DeepSeek-V4.1-Flash-1214`, Peak standard baseline): input $0.30 / output $1.20 per 1M tokens — https://api-docs.deepseek.com/quick_start/pricing/ — checked 2026-12-20
- Prompt caching (`deepseek-flash`, Peak): cache miss $0.30 / cache hit $0.006 per 1M tokens — https://api-docs.deepseek.com/quick_start/pricing/ — checked 2026-12-20
- Async / Off-Peak note: DeepSeek retired legacy `deepseek-chat`/`deepseek-reasoner` in favor of its 2-model V4 lineup and halves token rates during Off-Peak UTC (all times outside 01:00–04:00 & 06:00–10:00 UTC Mon–Fri), modeled as the 50% async batch-equivalent discount for 24h-tolerant traffic — https://api-docs.deepseek.com/quick_start/pricing/ — checked 2026-12-20

## Together AI (Hosted Open-Weight Serverless)
- `meta-models/Muse-Spark-Open-816B-A42B` (Meta Flagship Open-Weight): input $1.25 / output $4.25 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- Prompt caching (`Muse-Spark-Open-816B-A42B`): write $1.25 / read $0.15 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- `meta-models/Muse-Glimmer-30B` (Meta Mid-Tier Open-Weight): input $0.35 / output $1.50 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- Prompt caching (`Muse-Glimmer-30B`): write $0.35 / read $0.04 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- `zai-org/GLM-5.3-Flash` (Small Open-Weight w/ caching): input $0.15 / output $0.50 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- Prompt caching (`GLM-5.3-Flash`): write $0.15 / read $0.03 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- `Qwen/Qwen3.5-9B` (Small Open-Weight uncached): input $0.17 / output $0.25 per 1M tokens — https://docs.together.ai/docs/serverless-models — checked 2026-12-20
- Batch Inference API: up to 50% off standard serverless rates for asynchronous workloads — https://www.together.ai/pricing — checked 2026-12-20
