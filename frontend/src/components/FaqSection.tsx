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
  <section aria-labelledby="faq-heading" className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm sm:p-6">
    <h2 id="faq-heading" className="text-lg font-semibold text-slate-900">
      Methodology &amp; FAQ
    </h2>
    <dl className="mt-4 grid grid-cols-1 gap-4 md:grid-cols-2">
      {FAQS.map((item) => (
        <div key={item.q} className="rounded-xl border border-slate-100 bg-slate-50/70 p-4">
          <dt className="text-sm font-semibold text-slate-900">{item.q}</dt>
          <dd className="mt-1 text-xs leading-relaxed text-slate-600">{item.a}</dd>
        </div>
      ))}
    </dl>
  </section>
);
