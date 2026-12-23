import { useState } from "react";
import { Check } from "lucide-react";

const STEPS = [
  {
    kicker: "01 · Intake",
    title: "Describe your traffic or edit exact token volumes.",
    text: "Paste a plain-English description or fill in requests, input/output tokens, prefix share, and batchable percentage. AI-guessed fields are flagged for review before any math runs.",
    points: [
      "6 providers across flagship, mid-tier, and small classes",
      "Strict JSON schema validation + manual fallback if AI is off",
      "Draft inputs saved automatically in browser localStorage"
    ]
  },
  {
    kicker: "02 · Waterfall",
    title: "Sequential optimization without double-counting.",
    text: "Most calculators inflate savings by adding caching percentages onto models they just told you to drop. TokenTrim computes every lever strictly in order.",
    points: [
      "Model Downgrade -> Smart Routing -> Prompt Caching -> Batch API",
      "Respects provider cache floors (1,024 vs 4,096 prefix tokens)",
      "Every rate traces to official Dec 2026 pricing docs"
    ]
  },
  {
    kicker: "03 · Share & Route",
    title: "Send your team a verified public link with a live OG card.",
    text: "Share `/r/{slug}` in Slack or with finance — email and company details are stripped automatically while your monthly and annual savings render into a crisp PNG preview.",
    points: [
      "Zero login required to view full audit results",
      "Honest verdict when waste is under $50/mo",
      "Optional +20% Meterline committed capacity above $1,000/mo"
    ]
  }
];

export function HowItWorks() {
  const [active, setActive] = useState(0);
  const current = STEPS[active];

  return (
    <section id="how" aria-labelledby="how-heading" className="mx-auto max-w-5xl px-4 py-14 sm:px-6">
      <div className="space-y-2">
        <span className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-[0.16em] text-emerald-900">
          <span className="h-px w-5 bg-emerald-900/40" aria-hidden="true" />
          How it works
        </span>
        <h2 id="how-heading" className="max-w-xl text-3xl font-medium tracking-tight text-emerald-950 sm:text-4xl">
          From messy prompts to an auditable savings plan.
        </h2>
      </div>

      <div className="mt-8 grid grid-cols-1 gap-6 lg:grid-cols-12">
        <div className="space-y-3 lg:col-span-6">
          {STEPS.map((step, idx) => {
            const isSelected = idx === active;
            return (
              <button
                key={step.kicker}
                type="button"
                onClick={() => setActive(idx)}
                className={`w-full rounded-2xl border p-5 text-left transition ${
                  isSelected
                    ? "border-emerald-800/25 bg-white/85 shadow-sm"
                    : "border-emerald-900/10 bg-white/45 opacity-75 hover:bg-white/65 hover:opacity-100"
                }`}
              >
                <span className="text-xs font-semibold uppercase tracking-widest text-emerald-700">
                  {step.kicker}
                </span>
                <h3 className="mt-1.5 text-lg font-medium text-emerald-950">{step.title}</h3>
                <p className="mt-1.5 text-sm leading-relaxed text-emerald-900/80">{step.text}</p>
              </button>
            );
          })}
        </div>

        <div className="tt-glass-card flex flex-col justify-between rounded-2xl p-6 lg:col-span-6">
          <div>
            <div className="flex items-center justify-between border-b border-emerald-900/10 pb-3">
              <span className="text-xs font-semibold uppercase tracking-wider text-emerald-800">
                {current.kicker}
              </span>
              <div className="flex gap-1">
                {STEPS.map((s, idx) => (
                  <button
                    key={s.kicker}
                    type="button"
                    aria-label={`Select ${s.kicker}`}
                    aria-pressed={idx === active}
                    onClick={() => setActive(idx)}
                    className="inline-flex min-h-[28px] min-w-[28px] items-center justify-center rounded-full p-1 transition hover:bg-emerald-900/5"
                  >
                    <span
                      className={`h-1.5 rounded-full transition-all ${
                        idx === active ? "w-7 bg-emerald-800" : "w-3.5 bg-emerald-900/25"
                      }`}
                    />
                  </button>
                ))}
              </div>
            </div>

            <div className="mt-5 space-y-3">
              {current.points.map((pt) => (
                <div
                  key={pt}
                  className="flex items-start gap-3 rounded-xl border border-emerald-900/10 bg-emerald-50/70 px-3.5 py-3 text-sm text-emerald-950"
                >
                  <span className="mt-0.5 inline-flex h-5 w-5 shrink-0 items-center justify-center rounded-full bg-emerald-700 text-white">
                    <Check className="h-3 w-3" aria-hidden="true" />
                  </span>
                  <span>{pt}</span>
                </div>
              ))}
            </div>
          </div>

          <div className="mt-6 rounded-xl bg-emerald-950 p-4 text-xs text-emerald-50">
            <div className="flex items-center justify-between font-mono text-emerald-300">
              <span>PIPELINE INVARIANT</span>
              <span>ZERO DOUBLE-COUNTING</span>
            </div>
            <p className="mt-1.5 text-emerald-100/90">
              Downgrade + Routing + Caching + Batch always sum to Baseline minus Optimized to the exact cent.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
