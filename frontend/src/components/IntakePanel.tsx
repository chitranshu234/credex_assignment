import React, { useState } from "react";
import { Sparkles, AlertTriangle, Loader2 } from "lucide-react";

const SAMPLE_PROMPTS = [
  "We run a support bot on GPT-4-class models, about 40k chats a month, long system prompt, and a nightly job that tags 200k tickets.",
  "Coding assistant on Claude Opus for 15k requests/mo (~4,500 input tokens with repo context, 800 output tokens) plus a RAG search summariser doing 60k calls/mo."
];

interface IntakePanelProps {
  aiAvailable: boolean;
  isParsing: boolean;
  statusBanner: { kind: "info" | "warning" | "success"; text: string } | null;
  onParse: (description: string) => Promise<void>;
  onJumpToManual: () => void;
}

export const IntakePanel: React.FC<IntakePanelProps> = ({
  aiAvailable,
  isParsing,
  statusBanner,
  onParse,
  onJumpToManual
}) => {
  const [description, setDescription] = useState("");
  const maxChars = 2000;

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    if (!description.trim() || isParsing) return;
    await onParse(description.trim());
  }

  return (
    <section
      aria-labelledby="intake-heading"
      className="rounded-2xl border border-emerald-900/12 bg-white/75 p-4 sm:p-5"
    >
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2.5">
          <span className="inline-flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-100 text-emerald-800">
            <Sparkles className="h-4 w-4" aria-hidden="true" />
          </span>
          <div>
            <h2 id="intake-heading" className="text-sm font-semibold text-emerald-950 sm:text-base">
              Describe your LLM workload in plain English
            </h2>
            <p className="text-xs text-emerald-900/75">
              AI only extracts fields for your review — all pricing &amp; savings math is deterministic.
            </p>
          </div>
        </div>
        <span
          className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ${
            aiAvailable
              ? "bg-emerald-100 text-emerald-900 ring-1 ring-emerald-700/20"
              : "bg-emerald-900/5 text-emerald-900/80 ring-1 ring-emerald-900/12"
          }`}
        >
          {aiAvailable ? "AI intake ready" : "Manual mode (AI off)"}
        </span>
      </div>

      <form onSubmit={handleSubmit} className="mt-3.5 space-y-3">
        <div>
          <label htmlFor="workload-description" className="sr-only">
            Plain-English workload description
          </label>
          <textarea
            id="workload-description"
            rows={3}
            maxLength={maxChars}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder='e.g. "We run a support bot on GPT-4-class models, about 40k chats a month, long system prompt, and a nightly job that tags 200k tickets."'
            className="w-full rounded-xl border border-emerald-900/15 bg-emerald-50/40 px-3.5 py-2.5 text-sm text-emerald-950 placeholder:text-emerald-900/45 focus:border-emerald-700 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-700/15"
          />
          <div className="mt-1.5 flex flex-wrap items-center justify-between gap-2 text-xs text-emerald-900/70">
            <div className="flex flex-wrap items-center gap-1.5">
              <span className="font-medium text-emerald-900">Try example:</span>
              {SAMPLE_PROMPTS.map((sample, idx) => (
                <button
                  key={idx}
                  type="button"
                  onClick={() => setDescription(sample)}
                  className="rounded-full border border-emerald-900/12 bg-white px-2.5 py-0.5 text-xs font-medium text-emerald-900 transition hover:bg-emerald-50"
                >
                  Example {idx + 1}
                </button>
              ))}
            </div>
            <span className="tabular-nums">
              {description.length}/{maxChars}
            </span>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            type="submit"
            disabled={!description.trim() || isParsing}
            className="inline-flex items-center gap-2 rounded-full bg-emerald-950 px-4 py-2 text-sm font-medium text-white shadow-sm transition hover:bg-emerald-900 disabled:cursor-not-allowed disabled:opacity-50"
          >
            {isParsing ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                Extracting workload...
              </>
            ) : (
              <>
                <Sparkles className="h-4 w-4" aria-hidden="true" />
                Extract fields for review
              </>
            )}
          </button>

          <button
            type="button"
            onClick={onJumpToManual}
            className="rounded-full border border-emerald-900/15 bg-white px-4 py-2 text-sm font-medium text-emerald-900 transition hover:bg-emerald-50"
          >
            Skip to manual builder
          </button>
        </div>
      </form>

      {statusBanner && (
        <div
          role={statusBanner.kind === "warning" ? "alert" : "status"}
          className={`mt-3.5 flex items-start gap-2.5 rounded-xl border px-3.5 py-2.5 text-sm ${
            statusBanner.kind === "warning"
              ? "border-amber-300/70 bg-amber-50/90 text-amber-950"
              : statusBanner.kind === "success"
                ? "border-emerald-300 bg-emerald-50 text-emerald-950"
                : "border-emerald-900/15 bg-white text-emerald-950"
          }`}
        >
          {statusBanner.kind === "warning" && (
            <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-700" aria-hidden="true" />
          )}
          <p>{statusBanner.text}</p>
        </div>
      )}
    </section>
  );
};
