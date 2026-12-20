# Landing Page Copy (`LANDING_COPY.md`)

## Hero Headline (9 words)
Cut your LLM API bill without hurting output quality.

## Subheadline (24 words)
Describe your workload or enter token counts to uncover benchmark-matched downgrades, routing, caching, and batch savings in 60 seconds without signing up.

## Primary CTA Copy
- **Hero / Intake CTA**: `Extract fields for review` / `Skip to manual builder`
- **Calculation CTA**: `Calculate savings breakdown`
- **High-Savings Post-Result CTA (`>\$1,000/mo`)**: `Claim & book a 15-min Meterline call`
- **Low-Savings Post-Result CTA (`<\$50/mo`)**: `Notify me when prices drop`

## Social Proof Block *(Mocked — clearly labeled for launch mockup)*
> **[MOCKED SOCIAL PROOF FOR LAUNCH PREVIEW]**
> - *"Switched our nightly ticket tagging from Sonnet to Haiku + Batch API and saved \$2,140/month in one afternoon without changing a single prompt."* — **VP Engineering, Series A DevTools Co.** *(mocked)*
> - *"Every calculator online told us caching would save 90%, ignoring our model swap. TokenTrim showed the real sequential math our CFO actually trusted."* — **Founding Engineer, Seed Support SaaS** *(mocked)*
> - **Mocked aggregate ticker**: *"Teams audited \$1.4M+ in annualized LLM spend across 6 providers."* *(mocked)*

## FAQ (5 Real Questions)

1. **Is my data stored?**
   Your workload draft stays in your browser's `localStorage` so refreshes never lose edits. Inputs and calculated results are saved to Postgres only when you click **Share public link** or submit your email to save a report—and your email and company name are always stripped from public `/r/{slug}` links.

2. **How accurate is this?**
   Every per-token rate, cache write/read multiplier, minimum cacheable prefix floor (e.g., 1,024 vs. 4,096 tokens), and batch discount traces directly to official provider pricing pages verified on December 20, 2026 (`PRICING_SOURCES.md`), paired with public Artificial Analysis Intelligence Index v5.1 scores (`MODEL_TIERS.md`).

3. **Do you double-count caching or batch savings on models you recommend replacing?**
   No. Optimization levers run in a strict non-double-counting waterfall: Model Downgrade first, Smart Routing second, Prompt Caching on the resulting target model mix third, and Batch API fourth.

4. **Why do you ask for email only after showing results?**
   Engineers bounce immediately from gated calculators. You get the complete breakdown, per-line reasoning, and top 3 model alternatives anonymously; email is optional only to archive the report, get price-drop alerts, or request a Meterline capacity walkthrough.

5. **Where do AI models run inside TokenTrim?**
   Only the optional plain-English parser calls an LLM—strictly validated against a JSON schema so you review every guessed token count before any math runs. All cost calculations and recommendations execute in deterministic server code.
