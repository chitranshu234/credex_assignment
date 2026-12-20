import React from "react";

const FAQS = [
  {
    q: "Is my data stored?",
    a: "Your calculator inputs persist locally in your browser so reloads never lose work. We only store a report in Postgres when you create a shareable link or save it with your email — and email/company details are always stripped from public report URLs."
  },
  {
    q: "How accurate is this?",
    a: "All token rates, cache write/read multipliers, minimum cacheable token thresholds, and batch discounts trace directly to official provider pricing pages verified on Dec 20, 2026. Benchmarks come from public leaderboards (Artificial Analysis Intelligence Index v5.1)."
  },
  {
    q: "Do you double-count caching or batching on models you tell me to replace?",
    a: "Never. We apply levers in strict sequence: Model Downgrade first, Smart Routing second, Prompt Caching on the resulting model mix third, and Batch API fourth. Every dollar reconciles cleanly to baseline minus optimized spend."
  },
  {
    q: "Do I have to enter an email or sign up first?",
    a: "No. You get the full cost breakdown, per-line recommendations, and top 3 model alternatives without logging in or sharing an email address."
  },
  {
    q: "What is Meterline's 20% committed capacity discount?",
    a: "Meterline pools committed API capacity across providers and runs a latency-aware routing gateway. The extra 20% is displayed separately on top of your self-serve optimized list cost so you can evaluate both honestly."
  }
];

export const FaqSection: React.FC = () => (
  <section id="faq" aria-labelledby="faq-heading" className="mx-auto max-w-5xl px-4 py-12 sm:px-6">
    <div className="tt-glass-card rounded-2xl p-6 sm:p-8">
      <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-[0.16em] text-emerald-900/75">
        <span className="h-px w-5 bg-emerald-900/40" aria-hidden="true" />
        Transparency
      </span>
      <h2 id="faq-heading" className="mt-2 text-2xl font-medium tracking-tight text-emerald-950">
        Methodology &amp; FAQ
      </h2>
      <dl className="mt-5 grid grid-cols-1 gap-4 md:grid-cols-2">
        {FAQS.map((item) => (
          <div key={item.q} className="rounded-xl border border-emerald-900/10 bg-white/75 p-4">
            <dt className="text-sm font-semibold text-emerald-950">{item.q}</dt>
            <dd className="mt-1.5 text-xs leading-relaxed text-emerald-900/80">{item.a}</dd>
          </div>
        ))}
      </dl>
    </div>
  </section>
);
