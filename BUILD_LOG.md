# Build Log

## Day 1 — 2026-12-20
**Hours worked:** 5
**Shipped today:**
- Researched and verified live December 20, 2026 official pricing pages across all 6 required providers (OpenAI GPT-6 series, Anthropic Claude 5.5 / Fable 5.2, Google Gemini 4 / 3.8 / 3.5, Mistral 5 / Large 4 / Ministral, DeepSeek V4 Pro & Flash, and Together AI open-weight serverless including Meta Muse Spark Open & Muse Glimmer 30B).
- Initialized Git repository on `main`, set up Spring Boot 3.5 + PostgreSQL Flyway schema (`V1__init.sql`), `ModelCatalogService`, non-double-counting `CostEngineService`, `IntakeSchemaValidator`, `IpRateLimiterService`, `$4.50/day` `DailySpendTrackerService`, `ReportService`, Java2D `OgImageService` (`/og/{slug}.png`), and `ResendEmailService`.
- Built the React + TypeScript + Tailwind frontend in a light-sage frosted glass workspace theme (`SkyBackdrop`, `IntakePanel`, `WorkloadBuilder` with `localStorage` persistence & AI-inferred badges, `LeverChart` SVG waterfall, `ResultsView` with conditional >$1k / <$50 Meterline banners, `CatalogTable`, `HowItWorks`, and `/r/:slug` shared report view).
- Set up `.github/workflows/ci.yml` and wrote 17 passing automated tests (14 Maven JUnit/MockMvc + 3 Vitest).
**Learned:**
- Official December 2026 pricing has important nuance that naive calculators miss: DeepSeek retired `deepseek-chat`/`deepseek-reasoner` into a 2-model V4 lineup with 50% peak/off-peak UTC splits, Gemini 4 uses implicit caching with a 4,096-token floor, and Mistral Large 4 scores lower (~25–26 AA v5.1) than Mistral 5 Flash (~38), so model naming alone cannot dictate "frontier" eligibility.
- Local Windows environment has JDK 26 and Maven 3.9.16 but no local PostgreSQL/Docker installed yet; using Flyway + H2 PostgreSQL-mode enabled verified schema/JPA test execution locally while targeting Neon/Supabase Postgres for live deployment.
**Stuck on:**
- Waiting on external API credentials (`LLM_API_KEY`, hosted Postgres connection string, `RESEND_API_KEY`) and real user interviews before testing live LLM intake end-to-end and deploying publicly.
**Tomorrow:**
- Wire hosted Postgres (Neon/Supabase) and live LLM API key, test adversarial plain-English prompts against `PlainEnglishIntakeService` (logging real failures/fixes in `PROMPTS.md`), and conduct/schedule the first real customer conversation.
