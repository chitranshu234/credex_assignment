import React, { useState } from "react";
import {
  ArrowRight,
  Check,
  Copy,
  Mail,
  PhoneCall,
  Share2,
  ShieldCheck,
  ExternalLink,
  Bell
} from "lucide-react";
import type { AuditSummaryResult, LeadCaptureResponse, PublicReportResponse } from "../types";
import { formatInt, formatUsd } from "../utils/format";
import { LeverChart } from "./LeverChart";

interface ResultsViewProps {
  summary: AuditSummaryResult;
  savedReport: PublicReportResponse | null;
  isPublicView: boolean;
  onGenerateShareLink: () => Promise<PublicReportResponse | null>;
  onSaveLead: (payload: {
    reportSlug: string;
    email: string;
    companyName?: string;
    roleTitle?: string;
    spendBand?: string;
    alertOnly: boolean;
  }) => Promise<LeadCaptureResponse>;
}

export const ResultsView: React.FC<ResultsViewProps> = ({
  summary,
  savedReport,
  isPublicView,
  onGenerateShareLink,
  onSaveLead
}) => {
  const [shareLoading, setShareLoading] = useState(false);
  const [copied, setCopied] = useState(false);
  const [copiedMd, setCopiedMd] = useState(false);

  const [email, setEmail] = useState("");
  const [companyName, setCompanyName] = useState("");
  const [roleTitle, setRoleTitle] = useState("");
  const [spendBand, setSpendBand] = useState("$1k-$5k/mo");
  const [leadSubmitting, setLeadSubmitting] = useState(false);
  const [leadError, setLeadError] = useState<string | null>(null);
  const [leadSuccess, setLeadSuccess] = useState<LeadCaptureResponse | null>(null);

  const isHighSavings = summary.savingsTier === "HIGH_SAVINGS";
  const isAlreadyEfficient = summary.savingsTier === "ALREADY_EFFICIENT";

  async function handleCopyShareLink() {
    setShareLoading(true);
    try {
      const report = savedReport ?? (await onGenerateShareLink());
      if (report) {
        const shareUrl = `${window.location.origin}/r/${report.slug}`;
        await navigator.clipboard?.writeText(shareUrl);
        setCopied(true);
        setTimeout(() => setCopied(false), 2500);
      }
    } finally {
      setShareLoading(false);
    }
  }

  async function handleCopyMarkdown() {
    const linesTable = summary.lineResults
      .map(
        (l) =>
          `| ${l.label} | ${l.currentModelDisplayName} (${formatUsd(l.currentMonthlyCostUsd, true)}) | ${l.recommendedModelDisplayName} (${formatUsd(l.optimizedMonthlyCostUsd, true)}) | -${formatUsd(l.directMonthlySavingsUsd, true)}/mo |`
      )
      .join("\n");

    const md = [
      `## TokenTrim LLM Cost Audit`,
      `- **Current spend:** ${formatUsd(summary.totalCurrentMonthlyCostUsd, true)}/mo`,
      `- **Optimized spend:** ${formatUsd(summary.totalOptimizedMonthlyCostUsd, true)}/mo (${summary.directSavingsPct}% reduction)`,
      `- **Annual direct savings:** ${formatUsd(summary.totalDirectAnnualSavingsUsd)}/yr`,
      "",
      "| Workload | Current | Recommended | Monthly Savings |",
      "| :--- | :--- | :--- | :--- |",
      linesTable
    ].join("\n");

    await navigator.clipboard?.writeText(md);
    setCopiedMd(true);
    setTimeout(() => setCopiedMd(false), 2500);
  }

  async function handleLeadSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!email.trim() || leadSubmitting) return;
    setLeadSubmitting(true);
    setLeadError(null);
    try {
      const report = savedReport ?? (await onGenerateShareLink());
      if (!report) {
        throw new Error("Could not save report snapshot.");
      }
      const response = await onSaveLead({
        reportSlug: report.slug,
        email: email.trim(),
        companyName: companyName.trim() || undefined,
        roleTitle: roleTitle.trim() || undefined,
        spendBand,
        alertOnly: isAlreadyEfficient
      });
      setLeadSuccess(response);
    } catch (err) {
      setLeadError(err instanceof Error ? err.message : "Failed to save report.");
    } finally {
      setLeadSubmitting(false);
    }
  }

  return (
    <section aria-labelledby="results-heading" className="space-y-5">
      {/* Headline summary panel */}
      <div className="rounded-2xl bg-gradient-to-br from-emerald-950 via-emerald-900 to-teal-950 p-5 text-white shadow-lg sm:p-7">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-emerald-200">
              {isPublicView ? "Shared Audit Snapshot" : "Your Instant LLM Cost Audit"}
            </p>
            {isPublicView ? (
              <h1 id="results-heading" className="mt-1 text-xl font-semibold text-white sm:text-2xl">
                {isAlreadyEfficient
                  ? "Your LLM stack is already lean"
                  : `You can save ${formatUsd(summary.totalDirectMonthlySavingsUsd)}/mo (${formatUsd(summary.totalDirectAnnualSavingsUsd)}/yr)`}
              </h1>
            ) : (
              <h2 id="results-heading" className="mt-1 text-xl font-semibold text-white sm:text-2xl">
                {isAlreadyEfficient
                  ? "Your LLM stack is already lean"
                  : `You can save ${formatUsd(summary.totalDirectMonthlySavingsUsd)}/mo (${formatUsd(summary.totalDirectAnnualSavingsUsd)}/yr)`}
              </h2>
            )}
          </div>

          {!isPublicView && (
            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={handleCopyMarkdown}
                className="inline-flex items-center gap-1.5 rounded-full bg-white/10 px-3.5 py-2 text-xs font-medium text-white ring-1 ring-white/20 transition hover:bg-white/20"
              >
                {copiedMd ? (
                  <>
                    <Check className="h-3.5 w-3.5 text-emerald-300" aria-hidden="true" />
                    Copied Markdown
                  </>
                ) : (
                  <>
                    <Copy className="h-3.5 w-3.5" aria-hidden="true" />
                    Copy Markdown
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={handleCopyShareLink}
                disabled={shareLoading}
                className="inline-flex items-center gap-2 rounded-full bg-white/15 px-4 py-2 text-xs font-medium text-white ring-1 ring-white/25 transition hover:bg-white/25 sm:text-sm"
              >
                {copied ? (
                  <>
                    <Check className="h-4 w-4 text-emerald-300" aria-hidden="true" />
                    Share link copied
                  </>
                ) : (
                  <>
                    <Share2 className="h-4 w-4" aria-hidden="true" />
                    {shareLoading ? "Creating link..." : "Share public link"}
                  </>
                )}
              </button>
            </div>
          )}
        </div>

        <div className="mt-5 grid grid-cols-1 gap-3.5 sm:grid-cols-3">
          <div className="rounded-xl bg-white/10 p-4 ring-1 ring-white/15">
            <p className="text-xs font-medium uppercase tracking-wide text-emerald-100/80">Current monthly spend</p>
            <p className="mt-1 text-3xl font-bold tabular-nums text-rose-200">
              {formatUsd(summary.totalCurrentMonthlyCostUsd, true)}
            </p>
            <p className="mt-1 text-xs text-emerald-100/70">List pricing before caching/batch</p>
          </div>

          <div className="rounded-xl bg-white/10 p-4 ring-1 ring-white/15">
            <p className="text-xs font-medium uppercase tracking-wide text-emerald-100/80">Optimized monthly spend</p>
            <p className="mt-1 text-3xl font-bold tabular-nums text-emerald-200">
              {formatUsd(summary.totalOptimizedMonthlyCostUsd, true)}
            </p>
            <p className="mt-1 text-xs text-emerald-100/70">
              {summary.directSavingsPct}% cut · {formatUsd(summary.totalMeterlineMonthlyCostUsd, true)} with Meterline
            </p>
          </div>

          <div className="rounded-xl bg-emerald-400/15 p-4 ring-1 ring-emerald-300/40">
            <p className="text-xs font-medium uppercase tracking-wide text-emerald-200">Annual direct savings</p>
            <p className="mt-1 text-3xl font-bold tabular-nums text-emerald-200">
              {formatUsd(summary.totalDirectAnnualSavingsUsd)}
            </p>
            <p className="mt-1 text-xs text-emerald-100/90">
              {formatUsd(summary.totalWithMeterlineAnnualSavingsUsd)}/yr incl. Meterline 20%
            </p>
          </div>
        </div>

        <p className="mt-4 text-sm text-emerald-50/90">{summary.headlineStatusMessage}</p>

        {savedReport && (
          <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-xl bg-black/25 px-3.5 py-2.5 text-xs text-emerald-50 ring-1 ring-white/15 sm:px-4">
            <span className="min-w-0 break-all">
              Public report URL:{" "}
              <a href={`/r/${savedReport.slug}`} className="font-mono text-emerald-200 underline">
                {window.location.origin}/r/{savedReport.slug}
              </a>
            </span>
            <div className="flex items-center gap-3">
              <a
                href={savedReport.ogImageUrl}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 text-emerald-100 hover:text-white"
              >
                OG Card Preview <ExternalLink className="h-3 w-3" aria-hidden="true" />
              </a>
              <button
                type="button"
                onClick={handleCopyShareLink}
                className="inline-flex items-center gap-1 font-medium text-emerald-200 hover:text-white"
              >
                <Copy className="h-3.5 w-3.5" aria-hidden="true" /> Copy
              </button>
            </div>
          </div>
        )}
      </div>

      {/* High-savings Meterline CTA (>$1,000/mo) */}
      {isHighSavings && (
        <div className="rounded-2xl border-2 border-emerald-600/50 bg-emerald-100/80 p-5 shadow-sm sm:p-6">
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
            <div className="space-y-1">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-800 px-3 py-0.5 text-xs font-semibold text-white">
                <PhoneCall className="h-3.5 w-3.5" aria-hidden="true" />
                High-Volume Savings Opportunity (&gt;$1,000/mo)
              </span>
              <h3 className="text-lg font-bold text-emerald-950">
                Capture an extra {formatUsd(summary.totalMeterlineIncrementalMonthlySavingsUsd)}/mo with Meterline
              </h3>
              <p className="text-sm text-emerald-900">
                Save your report below to book a 15-minute call with Meterline — get a flat 20% committed-capacity
                discount plus automated request routing across providers without changing your SDK calls.
              </p>
            </div>
            <a
              href="#save-report-card"
              className="inline-flex shrink-0 items-center justify-center gap-2 rounded-full bg-emerald-950 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-900"
            >
              Claim &amp; book call
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </a>
          </div>
        </div>
      )}

      {/* Honest low-savings banner (<$50/mo) */}
      {isAlreadyEfficient && (
        <div className="rounded-2xl border border-emerald-900/15 bg-white/80 p-5 shadow-sm sm:p-6">
          <div className="flex items-start gap-3">
            <span className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-100 text-emerald-800">
              <Bell className="h-5 w-5" aria-hidden="true" />
            </span>
            <div>
              <h3 className="text-base font-semibold text-emerald-950">
                Honest verdict: no major savings left on the table right now
              </h3>
              <p className="mt-1 text-sm text-emerald-900/80">
                We found less than $50/month in optimization headroom. Re-architecting prompts or adding a router
                won&apos;t pay off yet — instead, enter your email below and we&apos;ll notify you when providers drop
                prices on your stack.
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Lever contribution chart */}
      <LeverChart
        levers={summary.aggregatedLevers}
        totalCurrentMonthlyCostUsd={summary.totalCurrentMonthlyCostUsd}
      />

      {/* Per-line breakdowns + Top 3 model comparisons */}
      <div className="space-y-4">
        <h3 className="text-base font-semibold text-emerald-950">Per-line breakdown &amp; top 3 alternatives</h3>
        {summary.lineResults.map((line, idx) => (
          <article
            key={idx}
            className="rounded-2xl border border-emerald-900/12 bg-white/85 p-4 shadow-sm sm:p-5"
          >
            <div className="flex flex-wrap items-start justify-between gap-3 border-b border-emerald-900/10 pb-4">
              <div>
                <div className="flex flex-wrap items-center gap-2">
                  <h4 className="text-base font-semibold text-emerald-950">{line.label}</h4>
                  <span className="rounded-full bg-emerald-100/80 px-2.5 py-0.5 text-xs font-medium text-emerald-900">
                    {formatInt(line.requestsPerMonth)} req/mo · {formatInt(line.avgInputTokens)} in /{" "}
                    {formatInt(line.avgOutputTokens)} out
                  </span>
                </div>
                <p className="mt-1.5 flex flex-wrap items-center gap-1.5 text-sm text-emerald-900">
                  <span className="font-medium">{line.currentModelDisplayName}</span>
                  <span className="font-mono text-emerald-800/75">({formatUsd(line.currentMonthlyCostUsd, true)}/mo)</span>
                  <ArrowRight className="h-4 w-4 text-emerald-700" aria-hidden="true" />
                  <span className="font-semibold text-emerald-800">{line.recommendedModelDisplayName}</span>
                  {line.routedSmallModelDisplayName && (
                    <span className="text-xs text-teal-700">
                      + {line.routingEasySharePct}% routed to {line.routedSmallModelDisplayName}
                    </span>
                  )}
                  <span className="font-mono font-semibold text-emerald-800">
                    ({formatUsd(line.optimizedMonthlyCostUsd, true)}/mo)
                  </span>
                </p>
              </div>
              <div className="text-right">
                <p className="text-xs text-emerald-900/70">Direct savings</p>
                <p className="text-lg font-bold tabular-nums text-emerald-800">
                  -{formatUsd(line.directMonthlySavingsUsd, true)}/mo
                </p>
              </div>
            </div>

            <p className="mt-3 text-sm text-emerald-900/90">{line.recommendationReason}</p>
            <p className="mt-1 text-xs text-emerald-900/70">{line.routingAssumptionNote}</p>

            {line.optimizationNotes.length > 0 && (
              <ul className="mt-2 space-y-1 text-xs text-amber-900">
                {line.optimizationNotes.map((note, nIdx) => (
                  <li key={nIdx} className="rounded-lg bg-amber-50 px-2.5 py-1 ring-1 ring-amber-200/70">
                    {note}
                  </li>
                ))}
              </ul>
            )}

            <div className="mt-4">
              <p className="mb-2 text-xs font-semibold uppercase tracking-wide text-emerald-900/65">
                Top 3 benchmark-qualified model options
              </p>
              <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
                {line.topThreeOptions.map((opt) => (
                  <div
                    key={opt.modelId}
                    className={`rounded-xl border p-3 ${
                      opt.recommended
                        ? "border-emerald-600/40 bg-emerald-50/80"
                        : "border-emerald-900/10 bg-white/70"
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <p className="text-sm font-semibold text-emerald-950">{opt.displayName}</p>
                        <p className="text-[11px] text-emerald-900/70">
                          {opt.providerDisplayName} · {opt.qualityTierLabel}
                        </p>
                      </div>
                      {opt.recommended && (
                        <span className="rounded-full bg-emerald-700 px-2 py-0.5 text-[10px] font-bold uppercase text-white">
                          Best
                        </span>
                      )}
                    </div>
                    <p className="mt-2 text-base font-bold tabular-nums text-emerald-950">
                      {formatUsd(opt.monthlyBaselineCostUsd, true)}
                      <span className="text-xs font-normal text-emerald-900/70">/mo baseline</span>
                    </p>
                    <p className="mt-1 text-[11px] text-emerald-900/75">{opt.tradeoffNote}</p>
                  </div>
                ))}
              </div>
            </div>
          </article>
        ))}
      </div>

      {/* Post-results Email Capture */}
      {!isPublicView && (
        <div
          id="save-report-card"
          className="rounded-2xl border border-emerald-900/15 bg-white/85 p-5 shadow-sm sm:p-6"
        >
          <div className="flex items-start gap-3">
            <span className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-emerald-100 text-emerald-800">
              <Mail className="h-5 w-5" aria-hidden="true" />
            </span>
            <div>
              <h3 className="text-base font-semibold text-emerald-950">
                {isAlreadyEfficient
                  ? "Tell me when prices drop for my stack"
                  : "Email & save this report (free public URL + Meterline option)"}
              </h3>
              <p className="mt-0.5 text-xs text-emerald-900/75">
                Your email and company name are never shown on the public share link.
              </p>
            </div>
          </div>

          {leadSuccess ? (
            <div className="mt-4 rounded-xl border border-emerald-300 bg-emerald-50 p-4 text-sm text-emerald-950">
              <p className="flex items-center gap-1.5 font-semibold">
                <ShieldCheck className="h-4 w-4 text-emerald-700" aria-hidden="true" />
                {leadSuccess.message}
              </p>
              <p className="mt-1.5 text-xs text-emerald-900">
                Shareable URL:{" "}
                <a href={`/r/${leadSuccess.reportSlug}`} className="font-mono underline">
                  {window.location.origin}/r/{leadSuccess.reportSlug}
                </a>
              </p>
              {leadSuccess.meterlineCallOffered && (
                <p className="mt-2 rounded-lg bg-white px-3 py-2 text-xs font-medium text-emerald-950 ring-1 ring-emerald-200">
                  Because your monthly savings exceed $1,000/mo, a Meterline solutions architect can review your routing
                  architecture and lock in a flat 20% committed discount.
                </p>
              )}
            </div>
          ) : (
            <form onSubmit={handleLeadSubmit} className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <div>
                <label htmlFor="lead-email" className="block text-xs font-medium text-emerald-950">
                  Work email *
                </label>
                <input
                  id="lead-email"
                  type="email"
                  required
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="founder@company.com"
                  className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-3 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="lead-company" className="block text-xs font-medium text-emerald-950">
                  Company (optional)
                </label>
                <input
                  id="lead-company"
                  type="text"
                  maxLength={200}
                  value={companyName}
                  onChange={(e) => setCompanyName(e.target.value)}
                  placeholder="Acme AI"
                  className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-3 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="lead-role" className="block text-xs font-medium text-emerald-950">
                  Role (optional)
                </label>
                <input
                  id="lead-role"
                  type="text"
                  maxLength={120}
                  value={roleTitle}
                  onChange={(e) => setRoleTitle(e.target.value)}
                  placeholder="CTO / Staff Engineer"
                  className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-3 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="lead-spend" className="block text-xs font-medium text-emerald-950">
                  Monthly LLM spend band
                </label>
                <select
                  id="lead-spend"
                  value={spendBand}
                  onChange={(e) => setSpendBand(e.target.value)}
                  className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-3 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                >
                  <option value="<$500/mo">Under $500/mo</option>
                  <option value="$500-$1k/mo">$500 – $1,000/mo</option>
                  <option value="$1k-$5k/mo">$1,000 – $5,000/mo</option>
                  <option value="$5k-$25k/mo">$5,000 – $25,000/mo</option>
                  <option value="$25k+/mo">$25,000+/mo</option>
                </select>
              </div>

              {leadError && (
                <p role="alert" className="text-sm text-rose-700 sm:col-span-2 lg:col-span-4">
                  {leadError}
                </p>
              )}

              <div className="flex items-center justify-end pt-1 sm:col-span-2 lg:col-span-4">
                <button
                  type="submit"
                  disabled={leadSubmitting}
                  className="inline-flex items-center gap-2 rounded-full bg-emerald-950 px-5 py-2.5 text-sm font-semibold text-white transition hover:bg-emerald-900 disabled:opacity-60"
                >
                  <Mail className="h-4 w-4" aria-hidden="true" />
                  {leadSubmitting
                    ? "Saving report..."
                    : isAlreadyEfficient
                      ? "Notify me on price drops"
                      : "Save & email report"}
                </button>
              </div>
            </form>
          )}
        </div>
      )}
    </section>
  );
};
