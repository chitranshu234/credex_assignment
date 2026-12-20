# Go-To-Market Plan (`GTM.md`)

## Exact Target User
**Staff / Founding Engineer or VP of Engineering at a Seed-to-Series-A B2B SaaS company (8–45 employees, \$2,000–\$20,000/month LLM spend)** running two or more production AI features (typically a customer-facing copilot/RAG assistant plus background extraction, tagging, or summarization jobs) on frontier APIs without a dedicated FinOps or ML-infra team.

## The Trigger Moment
The afternoon the founder or finance lead forwards the monthly OpenAI or Anthropic invoice into `#eng-general` asking, *"Why did our AI bill double from \$4,100 to \$8,400 last month when user growth was 25%?"* Immediately afterward, the engineering lead searches: `"gpt vs claude vs gemini api cost calculator"`, `"prompt caching savings calculator"`, `"cheaper alternative to gpt for classification"`, and `"how to cut openai api bill without losing quality"`.

## Where They Spend Time Online
- **Newsletters**: *Latent Space* (swyx), *Pragmatic Engineer* (Gergely Orosz), *TLDR AI*, and *Ben's Bites*.
- **Discord / Slack Communities**: *Latent Space Discord* (`#deployment-and-ops`), *LlamaIndex / LangChain Discords* (`#production`), *Anthropic Developers Discord*, and *Rands Leadership Slack* (`#engineering-management`).
- **Forums & Feeds**: *Hacker News* (`Show HN` / LLM cost postmortems), *r/LocalLLaMA* & *r/LLMDevs*, and X lists curated around AI infrastructure builders (`@swyx`, `@simonw`, `@hwchase17`, `@eugeneyan`).

## Getting the First 100 Users in 30 Days (\$0 Paid Budget)
1. **Days 1–7 (Direct 1:1 outreach — target: 20 users)**: Message 30 engineering leads from personal network, alumni Slack groups, and YC/indie-founder Discords offering a 3-minute async bill tear-down using TokenTrim; record 3 live interviews and share their anonymized savings snapshots (with permission) as launch proof.
2. **Days 8–14 (Show HN + X Tear-Down Thread — target: +45 users)**: Publish an engineering-focused post titled *"Show HN: Why 70% of LLM cost calculators double-count caching (and what our waterfall found across 10 real workloads)"*, linking straight into TokenTrim's no-login calculator and `MODEL_TIERS.md` methodology.
3. **Days 15–30 (Open-source benchmark repo + Product Hunt + Newsletter pitches — target: +35 users)**: Release the model-pricing JSON & Java/TS waterfall formulas as a small GitHub repo, pitch a short 120-word data insight from early anonymized audits to *TLDR AI* and *Latent Space*, and launch on Product Hunt mid-week with real user-submitted report cards.

## The Meterline-Only Distribution Channel
**Anonymized Gateway Savings Benchmarks**: Because Meterline already routes live production requests across providers, Meterline sees exact real-world ratios (e.g., *"68% of B2B extraction workloads currently sent to \$8/1M frontier models clear schema checks on \$0.15/1M models"*). Every month, Meterline can publish an interactive *"State of LLM Waste"* benchmark backed by live gateway telemetry—embedding TokenTrim so prospects instantly compare their own workload against real industry peers. No pure calculator startup owns live cross-provider routing telemetry.

## Good Week-1 Numbers
- **60–100 unique calculators run** (completed audits, not pageviews)
- **>= 25% shareable link generation** (`/r/{slug}`)
- **12–18 emails captured** on high-savings reports (`>\$1,000/mo`)
- **3–5 discovery calls booked** with teams spending `>= \$3,000/mo`
