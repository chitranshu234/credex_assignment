import React, { useRef, useState } from "react";
import { Plus, Trash2, Calculator, RotateCcw, Loader2, Upload, FileSpreadsheet } from "lucide-react";
import { parseUsageCsv, SAMPLE_USAGE_CSV } from "../utils/usageCsvImport";
import type {
  CatalogResponse,
  ProviderId,
  QualityRequirement,
  TaskType,
  WorkloadLineDraft
} from "../types";

interface WorkloadBuilderProps {
  catalog: CatalogResponse;
  lines: WorkloadLineDraft[];
  isCalculating: boolean;
  errorMessage: string | null;
  onChangeLines: (next: WorkloadLineDraft[]) => void;
  onCalculate: () => Promise<void>;
  onResetDefaults: () => void;
}

function InferredBadge({ show }: { show: boolean }) {
  if (!show) return null;
  return (
    <span
      className="ml-1.5 inline-flex items-center rounded-full bg-amber-100 px-2 py-0.5 text-[10px] font-semibold uppercase tracking-wide text-amber-900"
      title="Estimated from AI intake or usage CSV — please review before calculating"
    >
      Inferred
    </span>
  );
}

const CODE_AGENT_PRESET: WorkloadLineDraft[] = [
  {
    id: "preset-code-1",
    label: "PR Review & Code Agent",
    provider: "ANTHROPIC",
    modelId: "claude-fable-5-2",
    requestsPerMonth: 12000,
    avgInputTokens: 4200,
    avgOutputTokens: 900,
    taskType: "CODE_GENERATION",
    qualityRequirement: "GOOD_ENOUGH",
    repeatedPrefixSharePct: 70,
    batchableSharePct: 0,
    inferredFields: []
  }
];

const LEAN_STACK_PRESET: WorkloadLineDraft[] = [
  {
    id: "preset-lean-1",
    label: "Lean Ticket Classifier",
    provider: "GOOGLE",
    modelId: "gemini-2.5-flash-lite",
    requestsPerMonth: 15000,
    avgInputTokens: 1200,
    avgOutputTokens: 200,
    taskType: "CLASSIFICATION_EXTRACTION",
    qualityRequirement: "CHEAPEST_THAT_WORKS",
    repeatedPrefixSharePct: 0,
    batchableSharePct: 0,
    inferredFields: []
  }
];

export const WorkloadBuilder: React.FC<WorkloadBuilderProps> = ({
  catalog,
  lines,
  isCalculating,
  errorMessage,
  onChangeLines,
  onCalculate,
  onResetDefaults
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const [csvFeedback, setCsvFeedback] = useState<{ kind: "success" | "error"; text: string } | null>(null);

  function applyCsvText(csvText: string) {
    try {
      const summary = parseUsageCsv(csvText, catalog.models);
      onChangeLines(summary.lines);
      const scaleNote =
        summary.scaledToMonthly && summary.observedDays
          ? ` (${summary.observedDays}-day export scaled to 30 days)`
          : "";
      const warnNote = summary.warnings.length > 0 ? ` ${summary.warnings.join(" ")}` : "";
      setCsvFeedback({
        kind: "success",
        text: `Imported ${summary.lines.length} workload line(s) from ${summary.sourceFormat.toUpperCase()} CSV${scaleNote}. Review inferred fields before calculating.${warnNote}`
      });
    } catch (err) {
      setCsvFeedback({
        kind: "error",
        text: err instanceof Error ? err.message : "Could not parse uploaded usage CSV."
      });
    }
  }

  async function handleCsvFileChange(e: React.ChangeEvent<HTMLInputElement>) {
    const file = e.target.files?.[0];
    if (!file) return;
    const text = await file.text();
    applyCsvText(text);
    e.target.value = "";
  }
  function updateLine(index: number, patch: Partial<WorkloadLineDraft>, clearField?: string) {
    const updated = lines.map((line, idx) => {
      if (idx !== index) return line;
      const nextInferred = clearField
        ? line.inferredFields.filter((f) => f !== clearField)
        : line.inferredFields;
      return { ...line, ...patch, inferredFields: nextInferred };
    });
    onChangeLines(updated);
  }

  function handleProviderChange(index: number, newProvider: ProviderId) {
    const firstModel = catalog.models.find((m) => m.provider === newProvider);
    updateLine(
      index,
      {
        provider: newProvider,
        modelId: firstModel ? firstModel.id : ""
      },
      "modelId"
    );
  }

  function addLine() {
    const fallbackModel = catalog.models.find((m) => m.id === "claude-sonnet-5-5") ?? catalog.models[0];
    const next: WorkloadLineDraft = {
      id: `line-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      label: `Workload ${lines.length + 1}`,
      provider: fallbackModel.provider,
      modelId: fallbackModel.id,
      requestsPerMonth: 25000,
      avgInputTokens: 1500,
      avgOutputTokens: 350,
      taskType: "CHAT",
      qualityRequirement: "GOOD_ENOUGH",
      repeatedPrefixSharePct: 30,
      batchableSharePct: 0,
      inferredFields: []
    };
    onChangeLines([...lines, next]);
  }

  function removeLine(index: number) {
    if (lines.length <= 1) return;
    onChangeLines(lines.filter((_, i) => i !== index));
  }

  async function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    await onCalculate();
  }

  return (
    <section
      id="workload-builder"
      aria-labelledby="builder-heading"
      className="rounded-2xl border border-emerald-900/12 bg-white/75 p-4 sm:p-5"
    >
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-emerald-900/10 pb-3.5">
        <div>
          <h2 id="builder-heading" className="text-base font-semibold text-emerald-950">
            Review &amp; edit workload lines
          </h2>
          <p className="text-xs text-emerald-900/75">
            Form state persists across page reloads. Covers 6 providers and current Dec 2026 list rates.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-1.5">
          <button
            type="button"
            onClick={onResetDefaults}
            className="inline-flex items-center gap-1.5 rounded-full border border-emerald-900/15 bg-white px-3 py-1.5 text-xs font-medium text-emerald-900 hover:bg-emerald-50"
          >
            <RotateCcw className="h-3.5 w-3.5" aria-hidden="true" />
            Support + Tagger
          </button>
          <button
            type="button"
            onClick={() => onChangeLines(CODE_AGENT_PRESET)}
            className="rounded-full border border-emerald-900/15 bg-white px-3 py-1.5 text-xs font-medium text-emerald-900 hover:bg-emerald-50"
          >
            Code Agent
          </button>
          <button
            type="button"
            onClick={() => onChangeLines(LEAN_STACK_PRESET)}
            className="rounded-full border border-emerald-900/15 bg-white px-3 py-1.5 text-xs font-medium text-emerald-900 hover:bg-emerald-50"
          >
            Lean Stack (&lt;$50)
          </button>
          <input
            ref={fileInputRef}
            type="file"
            accept=".csv,text/csv"
            aria-label="Upload OpenAI or Anthropic usage CSV"
            onChange={handleCsvFileChange}
            className="sr-only"
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className="inline-flex items-center gap-1.5 rounded-full border border-emerald-900/15 bg-white px-3 py-1.5 text-xs font-medium text-emerald-900 hover:bg-emerald-50"
            title="Import OpenAI or Anthropic console usage CSV"
          >
            <Upload className="h-3.5 w-3.5" aria-hidden="true" />
            Import CSV
          </button>
          <button
            type="button"
            onClick={() => applyCsvText(SAMPLE_USAGE_CSV)}
            className="inline-flex items-center gap-1 rounded-full border border-emerald-900/15 bg-white px-3 py-1.5 text-xs font-medium text-emerald-900 hover:bg-emerald-50"
            title="Load a sample OpenAI/Anthropic billing CSV"
          >
            <FileSpreadsheet className="h-3.5 w-3.5" aria-hidden="true" />
            Sample CSV
          </button>
          <button
            type="button"
            onClick={addLine}
            disabled={lines.length >= 20}
            className="inline-flex items-center gap-1.5 rounded-full bg-emerald-100 px-3 py-1.5 text-xs font-semibold text-emerald-950 hover:bg-emerald-200/70 disabled:opacity-50"
          >
            <Plus className="h-3.5 w-3.5" aria-hidden="true" />
            Add workload line
          </button>
        </div>
      </div>

      {csvFeedback && (
        <div
          role={csvFeedback.kind === "error" ? "alert" : "status"}
          className={`mt-3 rounded-xl border px-3.5 py-2 text-xs ${
            csvFeedback.kind === "error"
              ? "border-rose-300 bg-rose-50 text-rose-900"
              : "border-emerald-300 bg-emerald-50 text-emerald-950"
          }`}
        >
          {csvFeedback.text}
        </div>
      )}

      <form onSubmit={handleSubmit} className="mt-4 space-y-4">
        {lines.map((line, index) => {
          const providerModels = catalog.models.filter((m) => m.provider === line.provider);
          const selectedModel = catalog.models.find((m) => m.id === line.modelId);
          const hasInferred = line.inferredFields.length > 0;

          return (
            <fieldset
              key={line.id}
              className="rounded-xl border border-emerald-900/12 bg-emerald-50/45 p-4 transition hover:border-emerald-800/25"
            >
              <legend className="sr-only">Workload line {index + 1}</legend>
              <div className="flex flex-wrap items-center justify-between gap-2 pb-3">
                <div className="flex flex-wrap items-center gap-2">
                  <span className="inline-flex h-6 w-6 items-center justify-center rounded-full bg-emerald-950 text-xs font-bold text-white">
                    {index + 1}
                  </span>
                  <input
                    aria-label={`Workload ${index + 1} label`}
                    type="text"
                    required
                    maxLength={120}
                    value={line.label}
                    onChange={(e) => updateLine(index, { label: e.target.value }, "label")}
                    className="rounded-lg border border-emerald-900/15 bg-white px-2.5 py-1 text-sm font-semibold text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  />
                  {hasInferred && (
                    <span className="rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-medium text-amber-900">
                      {line.inferredFields.length} inferred field(s)
                    </span>
                  )}
                </div>

                {lines.length > 1 && (
                  <button
                    type="button"
                    onClick={() => removeLine(index)}
                    aria-label={`Remove workload line ${line.label}`}
                    className="inline-flex items-center gap-1 rounded-full px-2.5 py-1 text-xs font-medium text-rose-700 hover:bg-rose-50"
                  >
                    <Trash2 className="h-3.5 w-3.5" aria-hidden="true" />
                    Remove
                  </button>
                )}
              </div>

              {line.reasoningNote && (
                <p className="mb-3 rounded-lg bg-white/85 px-3 py-1.5 text-xs text-emerald-900 ring-1 ring-emerald-900/10">
                  <strong className="font-medium">Intake note:</strong> {line.reasoningNote}
                </p>
              )}

              <div className="grid grid-cols-1 gap-3.5 sm:grid-cols-2 lg:grid-cols-4">
                <div>
                  <label htmlFor={`provider-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Current provider
                    <InferredBadge show={line.inferredFields.includes("modelId")} />
                  </label>
                  <select
                    id={`provider-${line.id}`}
                    value={line.provider}
                    onChange={(e) => handleProviderChange(index, e.target.value as ProviderId)}
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  >
                    {catalog.providers.map((p) => (
                      <option key={p.value} value={p.value}>
                        {p.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor={`model-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Current model
                    <InferredBadge show={line.inferredFields.includes("modelId")} />
                  </label>
                  <select
                    id={`model-${line.id}`}
                    value={line.modelId}
                    onChange={(e) => updateLine(index, { modelId: e.target.value }, "modelId")}
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  >
                    {providerModels.map((m) => (
                      <option key={m.id} value={m.id}>
                        {m.displayName} (${m.inputPer1M}/${m.outputPer1M} per 1M)
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor={`task-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Task type
                    <InferredBadge show={line.inferredFields.includes("taskType")} />
                  </label>
                  <select
                    id={`task-${line.id}`}
                    value={line.taskType}
                    onChange={(e) => updateLine(index, { taskType: e.target.value as TaskType }, "taskType")}
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  >
                    {catalog.taskTypes.map((t) => (
                      <option key={t.value} value={t.value}>
                        {t.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor={`quality-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Quality requirement
                    <InferredBadge show={line.inferredFields.includes("qualityRequirement")} />
                  </label>
                  <select
                    id={`quality-${line.id}`}
                    value={line.qualityRequirement}
                    onChange={(e) =>
                      updateLine(
                        index,
                        { qualityRequirement: e.target.value as QualityRequirement },
                        "qualityRequirement"
                      )
                    }
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  >
                    {catalog.qualityRequirements.map((q) => (
                      <option key={q.value} value={q.value}>
                        {q.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor={`req-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Requests / month
                    <InferredBadge show={line.inferredFields.includes("requestsPerMonth")} />
                  </label>
                  <input
                    id={`req-${line.id}`}
                    type="number"
                    min={1}
                    max={500000000}
                    required
                    value={line.requestsPerMonth}
                    onChange={(e) =>
                      updateLine(index, { requestsPerMonth: Math.max(1, Number(e.target.value)) }, "requestsPerMonth")
                    }
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm tabular-nums text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor={`in-tok-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Avg input tokens / req
                    <InferredBadge show={line.inferredFields.includes("avgInputTokens")} />
                  </label>
                  <input
                    id={`in-tok-${line.id}`}
                    type="number"
                    min={1}
                    max={1000000}
                    required
                    value={line.avgInputTokens}
                    onChange={(e) =>
                      updateLine(index, { avgInputTokens: Math.max(1, Number(e.target.value)) }, "avgInputTokens")
                    }
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm tabular-nums text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  />
                </div>

                <div>
                  <label htmlFor={`out-tok-${line.id}`} className="block text-xs font-medium text-emerald-950">
                    Avg output tokens / req
                    <InferredBadge show={line.inferredFields.includes("avgOutputTokens")} />
                  </label>
                  <input
                    id={`out-tok-${line.id}`}
                    type="number"
                    min={0}
                    max={384000}
                    required
                    value={line.avgOutputTokens}
                    onChange={(e) =>
                      updateLine(index, { avgOutputTokens: Math.max(0, Number(e.target.value)) }, "avgOutputTokens")
                    }
                    className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2.5 py-2 text-sm tabular-nums text-emerald-950 focus:border-emerald-700 focus:outline-none"
                  />
                </div>

                <div className="grid grid-cols-2 gap-2">
                  <div>
                    <label htmlFor={`prefix-${line.id}`} className="block text-xs font-medium text-emerald-950">
                      Repeated prefix %
                      <InferredBadge show={line.inferredFields.includes("repeatedPrefixSharePct")} />
                    </label>
                    <input
                      id={`prefix-${line.id}`}
                      type="number"
                      min={0}
                      max={100}
                      required
                      value={line.repeatedPrefixSharePct}
                      onChange={(e) =>
                        updateLine(
                          index,
                          { repeatedPrefixSharePct: Math.min(100, Math.max(0, Number(e.target.value))) },
                          "repeatedPrefixSharePct"
                        )
                      }
                      className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2 py-2 text-sm tabular-nums text-emerald-950 focus:border-emerald-700 focus:outline-none"
                    />
                  </div>
                  <div>
                    <label htmlFor={`batch-${line.id}`} className="block text-xs font-medium text-emerald-950">
                      24h batchable %
                      <InferredBadge show={line.inferredFields.includes("batchableSharePct")} />
                    </label>
                    <input
                      id={`batch-${line.id}`}
                      type="number"
                      min={0}
                      max={100}
                      required
                      value={line.batchableSharePct}
                      onChange={(e) =>
                        updateLine(
                          index,
                          { batchableSharePct: Math.min(100, Math.max(0, Number(e.target.value))) },
                          "batchableSharePct"
                        )
                      }
                      className="mt-1 w-full rounded-lg border border-emerald-900/15 bg-white px-2 py-2 text-sm tabular-nums text-emerald-950 focus:border-emerald-700 focus:outline-none"
                    />
                  </div>
                </div>
              </div>

              {selectedModel && (
                <p className="mt-2.5 text-[11px] text-emerald-900/75">
                  List rate: <span className="font-mono">${selectedModel.inputPer1M}/1M in</span> ·{" "}
                  <span className="font-mono">${selectedModel.outputPer1M}/1M out</span>
                  {selectedModel.supportsCaching && (
                    <>
                      {" "}
                      · Cache read <span className="font-mono">${selectedModel.cacheReadPer1M}/1M</span> (min{" "}
                      {selectedModel.minCacheableTokens} tokens)
                    </>
                  )}
                  {" · "}
                  <a
                    href={selectedModel.pricingUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="font-medium underline hover:text-emerald-950"
                  >
                    Official source
                  </a>
                </p>
              )}
            </fieldset>
          );
        })}

        {errorMessage && (
          <div role="alert" className="rounded-xl border border-rose-300 bg-rose-50 px-4 py-2.5 text-sm text-rose-900">
            {errorMessage}
          </div>
        )}

        <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
          <p className="text-xs text-emerald-900/75">
            No login or email required to calculate your savings breakdown.
          </p>
          <button
            type="submit"
            disabled={isCalculating}
            className="inline-flex items-center gap-2 rounded-full bg-emerald-700 px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-800 disabled:opacity-60"
          >
            {isCalculating ? (
              <>
                <Loader2 className="h-4 w-4 animate-spin" aria-hidden="true" />
                Calculating audit...
              </>
            ) : (
              <>
                <Calculator className="h-4 w-4" aria-hidden="true" />
                Calculate savings breakdown
              </>
            )}
          </button>
        </div>
      </form>
    </section>
  );
};
