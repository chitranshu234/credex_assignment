# Overspec by Meterline

Overspec is a free, zero-login LLM API cost optimizer that turns plain-English workload descriptions or structured traffic inputs into a deterministic, benchmark-backed savings report across 6 providers. Built for engineering leads and startup founders whose monthly LLM bills have quietly scaled on unoptimized frontier models, it surfaces immediate model-downgrade, routing, prompt-caching, and batch-API savings and routes high-headroom teams to Meterline's 20% committed-capacity gateway.

**Live Deployed URL:** https://credex-assignment-qrsq.onrender.com/  
**Demo Video:** https://drive.google.com/file/d/1JQL-hyskE_girQcNki5vW9x2xgF4-sZe/view?usp=sharing  
**Live Chrome Lighthouse (Mobile):** Performance `96` · Accessibility `100` · Best Practices `100` · SEO `100`

## Screenshots

- **Plain-English AI Intake & Live Extraction:**  
  ![Plain-English AI Intake](docs/screenshots/1-plain-english-intake.jpg)
- **Reviewed Workload Lines & `INFERRED` Badges:**  
  ![Reviewed Workload Lines](docs/screenshots/2-workload-inferred-review.jpg)
- **Audit Results, Waterfall Chart & High-Savings CTA:**  
  ![Audit Results Waterfall](docs/screenshots/3-results-waterfall.jpg)
- **Per-Line Breakdown, Top 3 Model Options & Lead Capture:**  
  ![Per-Line Breakdown and Top 3 Options](docs/screenshots/4-per-line-top3-options.jpg)
- **Dynamic 1200×630 Open Graph PNG Card (`/og/{slug}.png`):**  
  ![Dynamic OG Card](docs/screenshots/5-og-social-card.jpg)
- **Live Mobile Lighthouse Report (`96 / 100 / 100 / 100`):**  
  ![Lighthouse Mobile Report](docs/screenshots/6-lighthouse-mobile-audit.jpg)

## Quick Start

### Prerequisites
- Java 21+ and Apache Maven 3.9+
- Node.js 20+ and npm 10+
- PostgreSQL 16 (via `docker compose up -d` or hosted Postgres such as Neon / Supabase)

### 1. Configure Environment Variables
Copy `.env.example` to `.env` (never commit `.env`):
```powershell
Copy-Item .env.example .env
```

Required / optional environment variables:
- `DATABASE_URL` — JDBC Postgres URL (`jdbc:postgresql://localhost:5432/tokentrim`) or cloud `postgres://` / `postgresql://` URI (auto-normalized at boot by `PostgresUrlEnvironmentPostProcessor`)
- `DATABASE_USERNAME` / `DATABASE_PASSWORD` — Postgres credentials (auto-extracted if embedded in `DATABASE_URL`)
- `APP_BASE_URL` — Public base URL used for share links & OG image URLs (defaults to `RENDER_EXTERNAL_URL` or `http://localhost:8080`)
- `AI_ENABLED` (`true`/`false`) — Toggle plain-English LLM intake (app works 100% manually if `false`; **Import CSV** also populates workloads deterministically from OpenAI/Anthropic billing exports)
- `LLM_PROVIDER` (`openai` | `gemini` | `anthropic`), `LLM_API_KEY`, `LLM_MODEL`, optional `LLM_BASE_URL` (for OpenAI-compatible gateways)
- `LLM_DAILY_SPEND_CAP_USD` — Hard daily spend cap on server LLM key (default `4.50`)
- `RESEND_API_KEY`, `EMAIL_FROM` — Optional transactional email delivery via Resend

### 2. Run Locally
```powershell
# Start PostgreSQL (optional if using Neon/Supabase)
docker compose up -d

# Terminal 1: Start Spring Boot backend (port 8080)
cd backend
mvn spring-boot:run
# Or if PostgreSQL isn't running locally yet, use the file-backed H2 Postgres-compatibility profile:
# mvn spring-boot:run "-Dspring-boot.run.profiles=local"

# Terminal 2: Start Vite React dev server (port 5173)
cd frontend
npm install
npm run dev
```

### 3. Deploy
A multi-stage `Dockerfile` (with `fontconfig` + `ttf-dejavu` for Java2D Open Graph PNG rendering) and `render.yaml` Blueprint are included at the repo root. They compile the React/Tailwind bundle into `backend/src/main/resources/static` and package the Spring Boot JAR so `/`, `/r/{slug}` (with server-injected OG/Twitter meta tags), `/og/{slug}.png`, and `/api/*` run seamlessly on Render, Fly.io, or Railway backed by Neon/Supabase Postgres. Alternatively, deploy `frontend/` to Vercel (`VITE_API_BASE_URL` pointing to the Spring Boot host) and `backend/` via Docker.

## Decisions (5 Architectural Trade-Offs)

1. **Sequential deterministic waterfall vs. independent lever percentages**: Computing caching or batching independently on the baseline model inflates theoretical savings by double-counting tokens already eliminated by a model downgrade. We force strict sequential evaluation (`Downgrade -> Routing -> Caching -> Batch`) so every dollar reconciles exactly (`sum(levers) == baseline - optimized`). Trade-off: caching savings look smaller on a downgraded `$0.10/1M` model than on `$8.00/1M`, which is slightly less flashy visually but far more credible to engineers who actually audit bills.
2. **Server-side Java2D PNG rendering for `/og/{slug}.png` vs. headless Chromium / external OG service**: Rendering 1200×630 PNGs in Spring Boot with `BufferedImage` adds zero extra containers, zero network hops, and ~15ms render latency vs. spinning up Puppeteer/Playwright or adding a separate Node OG microservice. Trade-off: layout styling uses Java2D primitives instead of HTML/CSS flexbox.
3. **LLM strictly quarantined to intake extraction vs. letting AI explain or calculate results**: Keeping the LLM out of cost math and one-sentence recommendation reasons guarantees deterministic, zero-cost recalculations when users tweak sliders or load shared URLs. Trade-off: recommendation copy is template-composed from verified benchmark/lever data rather than freeform prose.
4. **H2 PostgreSQL-compatibility mode for CI tests vs. requiring Docker Testcontainers**: Running Maven integration tests against Flyway migrations on H2 `MODE=PostgreSQL` lets CI and any local contributor run `mvn test` in seconds without Docker installed. Trade-off: Postgres-specific DDL dialects must stick to standard ANSI/Flyway-portable SQL tested before production migration.
5. **Dual-mode SPA hosting (single Spring Boot container with dynamic `/r/{slug}` OG injection + optional separate Vite CDN)**: Because social crawlers (X, Slack, LinkedIn) don't execute React JS, serving `/r/{slug}` through Spring Boot injects live `og:image` and `twitter:card` tags directly into `index.html` while keeping the React bundle fast. Trade-off: separate static hosting (e.g., Vercel without edge middleware) would require proxying `/r/*` to the backend for social card crawlers.
