# Unit Economics (`UNIT_ECONOMICS.md`)

## Value of a Converted Meterline Customer
Meterline earns margin on two value streams: (1) reselling pooled committed-use API capacity at a flat 20% discount off provider list pricing, and (2) routing requests cleanly across models.

- **Target converted customer baseline**: An engineering team spending **\$8,000/month** list across providers today.
- After TokenTrim's direct optimizations (model downgrade + caching + batch), assume their optimized list spend lands around **\$4,500/month**; Meterline bills them **\$3,600/month** (flat 20% off optimized list) or captures **\$5,000/month** gross spend as their workloads expand over the year.
- **Conservative Gross Margin assumption**: Suppose Meterline buys bulk committed capacity from upstream providers at 32–35% below list and passes 20% to customers, retaining a **15% net platform take/gross margin** on routed spend (`\$4,500 * 15% = \$675/mo` gross profit, or **\$8,100 gross profit/year**; wait—using `\$5,000/mo` average contract size across 18 months at **18% blended gross margin** yields **\$900/mo** gross margin, **\$10,800/yr**).
- **Retention & LTV**: Assume **18-month average customer lifetime** (5.5% monthly logo churn, conservative for infra gateways; expansion offsets partial churn).
  - **Annual Contract Value (ACV, Meterline net billing)**: `\$3,600 * 12 = \$43,200/yr` (or `\$6,480/yr`–`\$10,800/yr` gross profit depending on committed tier).
  - **Customer LTV (gross profit)**: `\$675/mo * 18 months = \$12,150` per converted account.

## Customer Acquisition Cost (CAC) by GTM Channel
TokenTrim is a zero-paid-ad lead-generation tool, so CAC is driven by founder engineering time, LLM intake tokens, hosting, and sales-engineer call time:
- **Hosting + Resend + LLM intake key**: `~\$40/mo` infra + max `\$4.50/day` (`\$135/mo` ceiling; realistic `\$25/mo`) = **\$65/mo fixed cost**.
- **Organic Channels (Show HN / X / Dev Discords)**: Suppose 100 audits/mo come from 12 hours of founder engineering content (`\$600` implied time) -> `~\$6/audit`. At 2% audit-to-paid conversion, **organic CAC ≈ \$330 + \$400 sales-call time = \$730**.
- **Direct 1:1 Outreach / Teardowns**: Higher touch (`\$1,200` founder/AE hours for 20 targeted teams, 10% close rate -> 2 customers) -> **outbound-assisted CAC ≈ \$600–\$800**.
- **Gateway Telemetry Report Channel**: Near-zero marginal distribution cost once automated (`~\$400` CAC).
- **LTV : CAC ratio**: `\$12,150 / \$750 ≈ 16.2x` (payback under 1.2 months of gross profit).

## Funnel Conversion Rates Required for Profitability
Even on a single high-touch outbound-assisted month (`\$1,500` total monthly operating + time cost):
- **Break-even**: 1 customer every 8 months covers pure infra; **1 new customer/month** easily clears loaded sales-engineering time.
- Required funnel rates (per 1,000 monthly audits):
  - **1,000 completed audits** -> **350 high-savings (`>\$1k/mo`) reports** (35%)
  - **350 high-savings** -> **52 emails captured** (15% lead capture)
  - **52 emails** -> **13 discovery calls booked** (25% email-to-call)
  - **13 calls** -> **2–3 paying Meterline customers** (15–23% close rate)
  - Net **audit -> paying conversion = 0.25%**, generating **\$24,300–\$36,450 in new gross profit LTV/month**.

## Math to Drive \$1M ARR in 18 Months
Assume Meterline counts **net ARR** (`\$43,200/yr` net customer spend per account, or **\$60,000 ACV** for mid-market teams; let's use our conservative **\$43,200 ACV** = \$3,600/mo):
- Target: `\$1,000,000 / \$43,200 ≈ 23.15` -> **24 active paying customers** at Month 18.
- Accounting for ~15% cumulative churn over 18 months, TokenTrim must source **~28 total closed deals** over 18 months (**~1.6 new customers/month**).
- At `0.25%` audit-to-customer conversion: `28 / 0.0025 = 11,200` completed audits over 18 months = **~625 completed audits/month**.
- **What must be true**:
  1. Consistent top-of-funnel (~625 monthly audits via developer content, SEO for model-pricing comparisons, and shared `/r/{slug}` links achieving >= 15% viral coefficient).
  2. High-savings qualification holds (`>= 30%` of audited teams spend enough to exceed `\$1,000/mo` potential savings).
  3. Meterline's onboarding takes `< 15 minutes` (drop-in OpenAI/Anthropic base-URL swap) so `>= 20%` of booked calls actually convert to committed spend.
