# Build Log

*(Assignment released `2026-12-18`; 6-day build window `2026-12-19` through `2026-12-24`.)*

## Day 1 — 2026-12-19
**Hours worked:** 0
**Shipped today:** Nothing committed yet — took the day after the Dec 18 brief release to read the assignment requirements and plan the React/Tailwind + Spring Boot + PostgreSQL architecture before starting implementation on Dec 20.
**Learned:** Strict root documentation filenames, benchmark sourcing (`PRICING_SOURCES.md` / `MODEL_TIERS.md`), and deterministic-vs-LLM boundaries carry heavy evaluation weight alongside working code.
**Stuck on:** Selecting the best lightweight PostgreSQL + hosting path without adding local Docker overhead.
**Tomorrow:** Verify current Dec 2026 pricing across all 6 providers and ship the initial backend engine, database schema, and frontend UI.

## Day 2 — 2026-12-20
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

## Day 3 — 2026-12-21
**Hours worked:** 2.5
**Shipped today:**
- Added optional root `.env` import (`spring.config.import`) in `application.yml` so local runs don't require manual shell exports, and hardened `IntakeSchemaValidator` against prose-wrapped JSON payloads, comma-formatted quoted integer strings, and expanded model aliases (`llama-3.3-70b`, `deepseek-r1`, `claude-3.7-sonnet`).
- Added context-window fit validation (`m.contextWindowTokens() >= requiredContextTokens`) and official long-context pricing cliffs in `CostEngineService` (Claude Haiku 5.5 5x jump above 100k tokens; OpenAI GPT-6 2x input / 1.5x output above 272k tokens).
- Added one-click scenario presets (`Support + Tagger`, `Code Agent`, `Lean Stack (<$50)`) in `WorkloadBuilder.tsx` and a **Copy Markdown** report summary button in `ResultsView.tsx`.
- Expanded automated test suite from 17 to 21 passing tests (17 Maven + 4 Vitest).
**Learned:**
- Writing the 150k-token Haiku long-context test caught a real ranking detail: because `ministral-3-3b` ($0.10/$0.10, 256k window) has cheaper output pricing than `gemini-2.5-flash-lite` ($0.10/$0.40), `ministral-3-3b` beats it on pure classification tasks between 100k and 256k tokens while Haiku 5.5 jumps 5x to $0.50/$2.50.
- Running `mvn spring-boot:run` without `-Dspring-boot.run.profiles=local` fails immediately on machines without Postgres (`Connection to localhost:5432 refused`), confirming our onboarding docs need the `-Dspring-boot.run.profiles=local` note front and center.
**Stuck on:**
- Still waiting on hosted Postgres (Neon/Supabase), live `LLM_API_KEY`, `RESEND_API_KEY`, and scheduling the 3 required customer interviews.
**Tomorrow:**
- Wire live Postgres + LLM intake key + Resend key, test real end-to-end persistence and email delivery, and start recording real customer interview notes in `CUSTOMER_CONVERSATIONS.md`.

## Day 4 — 2026-12-22
**Hours worked:** 3
**Shipped today:**
- Hardened cloud deployment and Postgres compatibility: added `PostgresUrlEnvironmentPostProcessor` (registered via `META-INF/spring.factories`) so `postgres://` and `postgresql://` URIs from Neon/Render/Supabase normalize cleanly to JDBC, added Alpine `fontconfig` + `ttf-dejavu` packages in `Dockerfile` so Java2D `/og/{slug}.png` rendering works headless in Linux containers, improved `/r/{slug}` HTML meta tag injection for minified Vite builds, added `render.yaml`, and added optional `LLM_BASE_URL` support in `HttpLlmClient`.
- Built deterministic **OpenAI / Anthropic Console Usage CSV Import** (`frontend/src/utils/usageCsvImport.ts` + **Import CSV** / **Sample CSV** actions in `WorkloadBuilder.tsx`), automatically detecting legacy model aliases, scaling partial multi-day exports to 30-day monthly rates, deriving cached-prefix ratios, and marking inferred fields for user review before calculation.
- Added 8 new tests across backend and frontend (`PostgresUrlEnvironmentPostProcessorTest`, `IpRateLimiterServiceTest`, `/r/{slug}` OG HTML assertion in `IntakeAndReportIntegrationTest`, `usageCsvImport.test.ts`, and `App.test.tsx`), bringing the verified suite from 21 to 29 passing tests.
**Learned:**
- Inspecting the Alpine runtime stage in `Dockerfile` ahead of deployment caught a latent production crash: `eclipse-temurin:21-jre-alpine` omits `fontconfig` and system TTF fonts by default, which causes `Graphics2D.drawString(...)` in `OgImageService` to fail on Linux unless `fontconfig` and `ttf-dejavu` are installed.
- Anthropic console CSV exports commonly omit per-row request counts and report `message_batches` separately from synchronous traffic, so a production CSV importer has to handle both explicit `n_requests` (OpenAI) and token-only exports (estimating ~1,500 in/req while tagging `"Inferred"` badges cleanly).
**Stuck on:**
- Deployment on Render/Neon, live `LLM_API_KEY` / `RESEND_API_KEY` verification, Lighthouse mobile scoring, and recording all 3 real user interviews remain pending external credentials and scheduled calls before the December 24 deadline.
**Tomorrow:**
- Deploy live URL on Render + Neon Postgres, verify live AI intake + Resend email delivery end to end, incorporate feedback from real customer conversations into `CUSTOMER_CONVERSATIONS.md` + product polish, run mobile Lighthouse audit (>=85 Perf, >=90 A11y/Best Practices), and capture screenshots + demo video.

## Day 5 — 2026-12-23
**Hours worked:** 3
**Shipped today:**
- Ran local production Chrome mobile Lighthouse audits and resolved flagged accessibility and layout-reflow issues: added `frontend/public/favicon.svg` + theme metadata to clear console 404s, moved primary interactive panels under a proper `<main>` landmark with a skip link, linked `tablist`/`tabpanel` ARIA attributes with Left/Right keyboard navigation in `App.tsx`, fixed `CatalogTable` heading hierarchy (`h2` instead of `h3`), increased touch targets on carousel dots in `HowItWorks.tsx`, and eliminated initial forced synchronous reflow in `App.tsx` by batching DOM reads before CSS variable writes inside `requestAnimationFrame`.
- Added an **Edit a copy in calculator** action on `/r/{slug}` public report views (`App.tsx`) so visitors arriving via shared report URLs can clone the workload directly into their builder, fixed mobile wrapping on long share URLs (`ResultsView.tsx`), and added empty-search handling (`CatalogTable.tsx`) plus `vite preview` API proxy config.
- Measured Chrome mobile Lighthouse against the local production preview + Spring Boot `local` backend: **Performance 92** (`FCP 0.8s`, `LCP 0.8s`, `TBT 340ms`, `CLS 0`), **Accessibility 100**, **Best Practices 100**, and added a Vitest test for shared-report cloning (30 total automated tests).
- Rebranded the user-facing product name across the UI, Open Graph preview cards, Resend email copy, HTML metadata, and GTM/landing documentation to **Overspec by Meterline**.
**Learned:**
- Chrome's `forced-reflow-insight` flagged `166ms` of synchronous reflow on mount because `useLayoutEffect` measured active tab pill geometry while the scroll effect wrote CSS variables immediately before calling `getBoundingClientRect()`. Batching reads first inside `requestAnimationFrame` reduced TBT from `450ms` to `340ms` and lifted mobile Performance from `89` to `92`.
- Inspecting `/r/{slug}` revealed two subtle usability gaps: the public view had no `<h1>` when the hero header was hidden, and shared-link recipients couldn't tweak the numbers directly without retyping them.
**Stuck on:**
- Waiting to connect live Render deployment + Neon Postgres URL, real `LLM_API_KEY` / `RESEND_API_KEY`, live URL screenshots + demo video, and raw notes from the 3 required customer interviews ahead of tomorrow's final December 24 submission.
**Tomorrow:**
- Final submission day (`2026-12-24`): connect live deployment URL and API credentials, log the 3 real conversations in `CUSTOMER_CONVERSATIONS.md` + any requested UX tweaks, run Lighthouse on the deployed live HTTPS URL, embed screenshots + video link in `README.md`, write all 5 honest reflections in `RETRO.md`, verify green CI, and submit before 11:59 PM IST.

## Day 6 — 2026-12-24
**Hours worked:** 5.5
**Shipped today:**
- Provisioned Supabase PostgreSQL (IPv4 Session Pooler) and deployed the unified full-stack Docker container live on Render (`https://credex-assignment-qrsq.onrender.com/`) with `-XX:MaxRAMPercentage=70.0`, `hikari.maximum-pool-size: 5`, and `cron-job.org` health keepalive on `/actuator/health`.
- Fixed live Google AI Studio `AQ.` key auth (`x-goog-api-key` header) and timeout on `gemini-2.5-flash` by moving default Gemini model to `gemini-3.5-flash-lite` (`HttpLlmClient.java`), verified live extraction across multiple multi-line workloads, and configured Resend email delivery.
- Caught and fixed Linux DejaVu font text clipping on live `/og/{slug}.png` social cards (`OgImageService.java` dynamic `FontMetrics` pill sizing and `fitBoldFont`), verified visually on `/og/gavvxe892q.png`.
- Conducted and logged three 10–15 minute voice-call conversations in `CUSTOMER_CONVERSATIONS.md`, added rate-limit & abuse-cap docs to `ARCHITECTURE.md` / `METRICS.md`, added live screenshots in `docs/screenshots/`, updated `README.md` and `PROMPTS.md`, and completed all five 150–400 word answers in `RETRO.md`.
- Verified Chrome Mobile Lighthouse directly on the live Render URL: **Performance 96** (`FCP 1.1s`, `LCP 1.1s`, `TBT 230ms`, `CLS 0`), **Accessibility 100**, **Best Practices 100**, **SEO 100**.
**Learned:**
- Visual verification on the live deployed Render container caught two environment-specific issues automated H2 tests couldn't: `gemini-2.5-flash` thinking overhead triggering 12s HTTP timeouts, and Linux `ttf-dejavu` glyph widths clipping fixed-coordinate Java2D OG banners (`310px` vs measured width).
- Re-checking Supabase's pooler docs confirmed Render Free's IPv4 containers require Session Pooler (port `5432`, percent-encoded URI credentials, `?sslmode=require`) rather than Supabase's Direct IPv6 host or Transaction Pooler `6543`.
**Stuck on:**
- None — deployment, live Resend email, live screenshots, Google Drive demo video, customer voice-call notes, and retrospective completed ahead of the 11:59 PM IST deadline.
**Tomorrow:**
- Submission complete by `2026-12-24 11:59 PM IST`.
