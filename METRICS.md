# Product & Growth Metrics (`METRICS.md`)

A developer cost-audit tool is used quarterly or whenever an API invoice spikes—not daily. Optimizing for Daily Active Users (DAU) would push gimmicky notifications instead of high-trust, high-intent conversions.

## North Star Metric
**Qualified High-Savings Reports Shared or Saved per Week** *(reports with `> \$1,000/month` verified direct savings that either generate a shared URL `/r/{slug}` or capture a work email)*.

**Why this North Star**: It directly measures both product value (a team discovered meaningful, believable waste worth acting on or sharing with their CTO/finance lead) and Meterline pipeline creation (teams with enough monthly spend for committed capacity and routing to pay off). Tracking raw pageviews or low-value `\$5/mo` runs creates vanity noise; tracking shared/saved `>\$1k/mo` audits aligns engineering utility with revenue.

## 3 Input Metrics That Drive It
1. **Calculator Completion Rate (`Completed Audits / Landing Page Sessions`)**: Measures whether plain-English intake (with editable `"Inferred"` fields), OpenAI/Anthropic CSV import, and the 6-provider manual builder get visitors across the friction of estimating token counts.
2. **Share-Link Viral Coefficient (`New Sessions via /r/{slug} / Total Created Reports`)**: Measures whether founders/leads actually paste `/r/{slug}` (with dynamic OG savings cards) into Slack `#eng-general` or X/Twitter, bringing teammates and peers into the funnel at zero CAC.
3. **High-Savings Lead Capture Rate (`Emails Captured on >\$1k/mo Reports / Total >\$1k/mo Reports`)**: Measures trust in the results page—if engineers suspect inflated or double-counted math, they close the tab instead of entering a work email.

## What We Would Instrument First
Before adding complex cohort funnels, instrument **4 core backend/frontend events** tied to `report_slug` (no PII on analytics events):
1. `intake_parsed` (`ai_used`, `fallback_used`, `line_count`)
2. `audit_calculated` (`line_count`, `total_current_usd`, `total_savings_usd`, `savings_tier`)
3. `report_shared` (`slug`, `source = copy_link | og_referrer`)
4. `lead_captured` (`slug`, `savings_tier`, `alert_only`)

## What Number Would Make Us Change Direction
If after **200 completed audits** across real external visitors:
- **Calculator Completion Rate `< 25%`**: Plain-English intake or token-count estimation is still too confusing -> promote **OpenAI/Anthropic usage CSV upload** to the primary landing step above the plain-English text box instead of keeping it inside the builder toolbar.
- **High-Savings Lead Capture Rate `< 5%`** (even when savings > `\$1k/mo`): Users distrust the recommendations or don't understand Meterline's value -> add a side-by-side **live spot-check prompt runner** proving output quality parity on the recommended cheaper model before asking for email.
