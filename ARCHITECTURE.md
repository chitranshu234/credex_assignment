# Overspec Architecture (`ARCHITECTURE.md`)

## System Diagram

```mermaid
flowchart LR
    User["Founder / Eng Lead Browser"] -->|"1. Plain-English or Manual Form"| React["React + TypeScript + Tailwind SPA"]
    React -->|"POST /api/intake/parse (AI only)"| IntakeCtrl["IntakeController"]
    IntakeCtrl -->|"IP Rate Limit + $4.50/day Cap"| Guard["IpRateLimiter + DailySpendTracker"]
    Guard -->|"Valid JSON Schema"| LLM["External LLM API (OpenAI / Gemini / Anthropic)"]
    LLM -->|"Strict JSON Validation"| Validator["IntakeSchemaValidator"]
    Validator -->|"Extracted Fields + inferredFields badges"| React

    React -->|"2. Review/Edit -> POST /api/audit/calculate or /api/reports"| AuditCtrl["AuditController"]
    AuditCtrl -->|"100% Deterministic Waterfall"| Engine["CostEngineService + ModelCatalogService"]
    Engine -->|"Persist Report JSON + Slug"| PG[("PostgreSQL 16 (Flyway + JPA)")]

    React -->|"3. Post-Result Save -> POST /api/leads"| LeadCtrl["LeadController"]
    LeadCtrl -->|"IP Rate Limit + SHA-256 IP"| PG
    LeadCtrl -->|"Report URL Email"| Resend["Resend Transactional Email API"]

    Crawler["Twitter/X / Slack / LinkedIn Crawler"] -->|"GET /r/{slug}"| ShareCtrl["SharePageController"]
    ShareCtrl -->|"Inject Dynamic OG/Twitter Tags"| PG
    Crawler -->|"GET /og/{slug}.png"| OgGen["OgImageService (Java2D 1200x630 PNG)"]
```

## Data Flow: Plain-English Input to Final Report

1. **Optional Plain-English Extraction (`/api/intake/parse`) or Usage CSV Import (`usageCsvImport.ts`)**:
   - The user can enter a free-text description (max 2,000 chars), click a sample/preset, or upload an OpenAI/Anthropic console usage CSV (**Import CSV** / **Sample CSV**) directly in the browser without calling an LLM.
   - When using plain-English AI intake, `IpRateLimiterService` (15 req/hr/IP) and `DailySpendTrackerService` (hard cap at `$4.50/day < $5/day`) verify budget before any external call.
   - `HttpLlmClient` calls the configured LLM (`temperature=0.1`, JSON response mode, `12s` timeout, optional `LLM_BASE_URL` gateway override).
   - `IntakeSchemaValidator` strips optional markdown fences, validates JSON structure, resolves legacy model aliases (`gpt-4o` -> `gpt-6.2-sol`), enforces numeric bounds, and returns structured `IntakeLineSuggestion[]` with explicit `inferredFields`.
   - If AI is off, timed out, rate-limited, over daily budget, or fails validation, the backend returns `fallbackUsed: true` with a clear status message and the UI smoothly directs focus to the manual builder.
2. **Human Review & Persistence**:
   - Extracted values populate `WorkloadBuilder` in React, persisted in `localStorage` across page reloads. Any AI-guessed or CSV-estimated fields carry an amber `"Inferred"` badge. No cost is calculated until the user clicks **Calculate savings breakdown**.
3. **Deterministic Audit (`/api/audit/calculate` & `/api/reports`)**:
   - `CostEngineService` evaluates each line sequentially (`Baseline -> Model Downgrade -> Smart Routing -> Prompt Caching -> Batch Pricing -> Meterline 20% Committed Capacity`) using `BigDecimal` arithmetic rounded cleanly per stage so the sum of direct levers equals `Baseline - Optimized` to the exact cent.
   - Creating a shareable report stores `input_json` and `result_json` in `audit_reports` with a unique URL-safe `slug` and returns `PublicReportResponse` (no email or company metadata).
4. **Post-Result Lead Capture & Social Sharing**:
   - Only after seeing results, the user may enter work email + optional company/role/spend band (`POST /api/leads`), saved to `lead_captures` and dispatched via Resend (`ResendEmailService`).
   - Crawlers hitting `/r/{slug}` receive HTML with server-injected `og:*` and `twitter:*` meta tags pointing to dynamically rendered `/og/{slug}.png` (`OgImageService`).

## Why This Stack

- **React + TypeScript + Tailwind CSS (Vite)**: Requested stack and ideal for fast interactive forms, `localStorage` persistence, accessible SVG visualizations, and compact production bundles that clear Lighthouse mobile thresholds (`Performance >= 85`, `Accessibility >= 90`, `Best Practices >= 90`).
- **Java 21 + Spring Boot 3.5 + Maven**: Requested backend stack. Strong static typing via Java records + Bean Validation, `BigDecimal` financial precision (avoiding IEEE-754 floating-point drift), Flyway schema migrations, and built-in `BufferedImage`/Java2D rendering for `/og/{slug}.png` without needing headless Chrome or extra native image binaries.
- **PostgreSQL 16**: Durable relational storage for `audit_reports`, `lead_captures`, and atomic `daily_llm_usage` spend tracking; runs seamlessly on Neon/Supabase/Render Postgres in production and H2 PostgreSQL-compatibility mode in CI unit/integration tests.

## Keeping LLM Cost & Latency Bounded

- **Hard daily spend cap (`$4.50/day`)**: `DailySpendTrackerService` reserves `$0.02` worst-case cost in a synchronized DB-backed counter *before* firing an outbound HTTP request and reconciles actual token usage afterward. Even under coordinated abuse, spend cannot cross `$5/day`. When the cap is reached, `/api/intake/parse` skips the LLM and returns `fallbackUsed: true` with a clear banner directing the user to manual entry or CSV upload (zero downtime for cost calculations).
- **Per-IP rate limits & input size caps on both endpoints**:
  - **LLM Intake (`POST /api/intake/parse`)**: `2,000` max input characters (`@Size(max = 2000)`), `max_tokens = 1200`, and `15` requests/hour per client IP (resolved from `X-Forwarded-For` / remote IP via `IpRateLimiterService`). Exceeding 15 req/hr triggers graceful manual fallback (`fallbackUsed: true`).
  - **Lead Capture (`POST /api/leads`)**: Validated email/length bounds and `10` requests/hour per client IP via `IpRateLimiterService` (storing only a SHA-256 hash of client IP). Exceeding the limit rejects with HTTP `429 Too Many Requests` (`"Too many save attempts from this IP. Please try again later."`).
- **Bounded latency**: `HttpClient` uses a `5s` TCP connect timeout and `12s` request timeout. If exceeded, the API degrades gracefully to `fallbackUsed: true` rather than hanging the UI.
- **Zero LLM in calculation/results**: Recalculating edits, saving reports, and generating OG cards never invoke an LLM (`0ms` AI latency, `$0` AI cost).

## Scaling to 10,000 Reports per Day

At 10,000 reports/day (~0.12 req/sec average, ~2–5 req/sec peak):
1. **Distributed rate-limiting & daily spend guard**: Replace single-instance `ConcurrentHashMap` in `IpRateLimiterService` and JVM-synchronized `DailySpendTrackerService` with Redis atomic `INCRBYFLOAT` + sliding-window scripts so horizontally scaled Spring Boot replicas share one `$4.50/day` cap.
2. **CDN caching for static assets, catalog, and OG PNGs**: Cache `/og/{slug}.png` and `/api/catalog` behind Cloudflare/Fastly (`Cache-Control: public, max-age=86400`) and optionally persist generated PNGs to S3/R2 so repeat Twitter/Slack crawler hits never re-render Java2D bitmaps.
3. **Async transactional email outbox**: Move Resend HTTP calls off the `POST /api/leads` request thread into a transactional outbox table + worker queue with retries and dead-letter alerting.
4. **Database indexing & partitioning**: Tune HikariCP connection pools behind PgBouncer, add partial indexes on `lead_captures(created_at)`, and offload read-heavy `/api/reports/{slug}` lookups to a Postgres read replica or Redis TTL cache.
