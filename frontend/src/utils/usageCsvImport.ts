import type { ModelSpec, ProviderId, QualityRequirement, TaskType, WorkloadLineDraft } from "../types";

export interface CsvImportSummary {
  lines: WorkloadLineDraft[];
  sourceFormat: "openai" | "anthropic" | "generic";
  rowCount: number;
  observedDays: number | null;
  scaledToMonthly: boolean;
  warnings: string[];
}

export const SAMPLE_USAGE_CSV = [
  "date,model,n_requests,n_context_tokens_total,n_cached_context_tokens_total,n_generated_tokens_total",
  "2026-12-15,gpt-4o-2024-08-06,9500,26600000,11400000,4275000",
  "2026-12-16,gpt-4o-2024-08-06,10200,28560000,12240000,4590000",
  "2026-12-15,claude-3-5-haiku-20241022,32000,38400000,0,3840000",
  "2026-12-16,claude-3-5-haiku-20241022,34000,40800000,0,4080000"
].join("\n");

const MODEL_ALIASES: Array<{ match: RegExp; modelId: string }> = [
  { match: /^(gpt-4o-mini|o1-mini|o3-mini|o4-mini|gpt-5-mini|gpt-5-nano)/, modelId: "gpt-6-luna" },
  { match: /^(gpt-4\.1-mini|gpt-4\.1-nano|gpt-6-luna)/, modelId: "gpt-6-luna" },
  { match: /^(gpt-4o|gpt-4-turbo|gpt-4\.1\b|gpt-4\b|gpt-5\b|gpt-6\.2)/, modelId: "gpt-6.2-sol" },
  { match: /^(o1\b|o3\b|gpt-5-pro|gpt-6\.3)/, modelId: "gpt-6.3-astra" },
  { match: /claude.*haiku/, modelId: "claude-haiku-5-5" },
  { match: /claude.*opus.*(5|4-5|4\.5)|claude-fable/, modelId: "claude-fable-5-2" },
  { match: /claude.*opus/, modelId: "claude-opus-5-5" },
  { match: /claude.*sonnet/, modelId: "claude-sonnet-5-5" },
  { match: /gemini.*flash-lite|gemini.*lite/, modelId: "gemini-3.5-flash-lite" },
  { match: /gemini.*flash/, modelId: "gemini-3.8-flash" },
  { match: /gemini.*pro|gemini-4-carbon/, modelId: "gemini-4-carbon" },
  { match: /deepseek.*(r1|reasoner|v4-pro)/, modelId: "deepseek-v4-pro" },
  { match: /deepseek/, modelId: "deepseek-flash" },
  { match: /ministral-3/, modelId: "ministral-3-3b" },
  { match: /mistral.*nano/, modelId: "mistral-5-nano" },
  { match: /mistral.*large/, modelId: "mistral-large-4" },
  { match: /mistral/, modelId: "mistral-5-flash" },
  { match: /(llama|qwen|muse|together)/, modelId: "Muse-Spark-Open" }
];

interface AggregatedBucket {
  rawModel: string;
  model: ModelSpec;
  aliasMapped: boolean;
  requests: number;
  uncachedInputTokens: number;
  cacheReadTokens: number;
  cacheWriteTokens: number;
  outputTokens: number;
  batchTokens: number;
}

/**
 * Parses OpenAI, Anthropic, or generic LLM usage CSV exports into reviewable WorkloadLineDraft entries.
 * All cost calculation stays outside this helper in the deterministic Java backend.
 */
export function parseUsageCsv(csvText: string, catalogModels: ModelSpec[]): CsvImportSummary {
  const rows = parseCsvRows(csvText);
  if (rows.length < 2) {
    throw new Error("CSV must contain a header row and at least one usage row.");
  }

  const headers = rows[0].map(normalizeHeader);
  const col = {
    model: findCol(headers, ["model", "model_id", "model_name", "snapshot_id", "line_item"]),
    date: findCol(headers, ["date", "usage_date_utc", "usage_date", "start_time_iso", "start_time", "timestamp"]),
    requests: findCol(headers, ["n_requests", "num_requests", "num_model_requests", "requests", "request_count", "api_requests"]),
    input: findCol(headers, [
      "n_context_tokens_total",
      "input_tokens",
      "input_tokens_no_cache",
      "usage_input_tokens_no_cache",
      "prompt_tokens",
      "context_tokens",
      "input_token_count"
    ]),
    output: findCol(headers, [
      "n_generated_tokens_total",
      "output_tokens",
      "usage_output_tokens",
      "completion_tokens",
      "generated_tokens",
      "output_token_count"
    ]),
    cacheRead: findCol(headers, [
      "n_cached_context_tokens_total",
      "cache_read_input_tokens",
      "usage_input_tokens_cache_read",
      "input_cached_tokens",
      "cached_tokens",
      "cached_input_tokens"
    ]),
    cacheWrite: findCol(headers, ["cache_creation_input_tokens", "cache_write_input_tokens"]),
    usageType: findCol(headers, ["usage_type", "service_tier", "token_type", "batch", "is_batch"])
  };

  if (col.model < 0) {
    throw new Error("Could not locate a 'model' column in the CSV header.");
  }
  if (col.input < 0 && col.output < 0) {
    throw new Error("Could not locate token count columns (e.g. input_tokens / n_context_tokens_total).");
  }

  const sourceFormat: CsvImportSummary["sourceFormat"] =
    headers.includes("n_context_tokens_total") || headers.includes("n_requests")
      ? "openai"
      : headers.includes("cache_creation_input_tokens") || headers.includes("usage_date_utc")
        ? "anthropic"
        : "generic";

  const observedDates = new Set<string>();
  const buckets = new Map<string, AggregatedBucket>();
  const warnings: string[] = [];
  let dataRows = 0;

  for (let i = 1; i < rows.length; i++) {
    const row = rows[i];
    if (row.every((c) => !c.trim())) continue;

    const rawModel = (row[col.model] ?? "").trim();
    if (!rawModel) continue;

    dataRows++;
    if (col.date >= 0) {
      const dateStr = extractDateDay(row[col.date] ?? "");
      if (dateStr) observedDates.add(dateStr);
    }

    const resolved = resolveModelSpec(rawModel, catalogModels);
    if (!resolved) {
      warnings.push(`Skipped unrecognized model "${rawModel}".`);
      continue;
    }

    const requests = col.requests >= 0 ? parseNonNegativeInt(row[col.requests]) : 0;
    const input = col.input >= 0 ? parseNonNegativeInt(row[col.input]) : 0;
    const output = col.output >= 0 ? parseNonNegativeInt(row[col.output]) : 0;
    const cacheRead = col.cacheRead >= 0 ? parseNonNegativeInt(row[col.cacheRead]) : 0;
    const cacheWrite = col.cacheWrite >= 0 ? parseNonNegativeInt(row[col.cacheWrite]) : 0;

    if (input === 0 && output === 0 && cacheRead === 0) continue;

    const tierVal = col.usageType >= 0 ? (row[col.usageType] ?? "").toLowerCase() : "";
    const isBatchRow = tierVal.includes("batch") || tierVal === "true" || tierVal === "1";

    const existing = buckets.get(resolved.spec.id) ?? {
      rawModel,
      model: resolved.spec,
      aliasMapped: resolved.aliasMapped,
      requests: 0,
      uncachedInputTokens: 0,
      cacheReadTokens: 0,
      cacheWriteTokens: 0,
      outputTokens: 0,
      batchTokens: 0
    };

    existing.requests += requests;
    existing.uncachedInputTokens += input;
    existing.cacheReadTokens += cacheRead;
    existing.cacheWriteTokens += cacheWrite;
    existing.outputTokens += output;
    if (isBatchRow) {
      existing.batchTokens += input + cacheRead + cacheWrite;
    }
    buckets.set(resolved.spec.id, existing);
  }

  if (buckets.size === 0) {
    throw new Error("No valid non-zero LLM usage rows were found in the uploaded CSV.");
  }

  const observedDays = computeObservedDays(observedDates);
  const scaledToMonthly = observedDays !== null && observedDays > 0 && observedDays < 28;
  const monthScaleFactor = scaledToMonthly ? 30 / observedDays : 1;

  let index = 0;
  const lines: WorkloadLineDraft[] = Array.from(buckets.values()).map((bucket) => {
    index++;
    const hasOpenAiCombinedInput =
      sourceFormat === "openai" && bucket.uncachedInputTokens >= bucket.cacheReadTokens && bucket.cacheReadTokens > 0;
    const totalInputObserved = hasOpenAiCombinedInput
      ? bucket.uncachedInputTokens
      : bucket.uncachedInputTokens + bucket.cacheReadTokens + bucket.cacheWriteTokens;

    const hasExplicitRequests = bucket.requests > 0;
    const inferredFields: string[] = ["taskType", "qualityRequirement"];
    if (bucket.aliasMapped) {
      inferredFields.push("modelId");
    }

    const effectiveRawRequests = hasExplicitRequests
      ? bucket.requests
      : Math.max(1, Math.round(totalInputObserved / 1500));

    if (!hasExplicitRequests) {
      inferredFields.push("requestsPerMonth", "avgInputTokens", "avgOutputTokens");
    }

    const requestsPerMonth = Math.max(1, Math.round(effectiveRawRequests * monthScaleFactor));
    const avgInputTokens = Math.max(1, Math.round(totalInputObserved / effectiveRawRequests));
    const avgOutputTokens = Math.max(0, Math.round(bucket.outputTokens / effectiveRawRequests));

    const repeatedPrefixSharePct =
      totalInputObserved > 0 && bucket.cacheReadTokens > 0
        ? Math.min(95, Math.max(0, Math.round((bucket.cacheReadTokens / totalInputObserved) * 100)))
        : 0;
    if (bucket.cacheReadTokens === 0) {
      inferredFields.push("repeatedPrefixSharePct");
    }

    const batchableSharePct =
      totalInputObserved > 0 && bucket.batchTokens > 0
        ? Math.min(100, Math.round((bucket.batchTokens / totalInputObserved) * 100))
        : 0;
    if (bucket.batchTokens === 0) {
      inferredFields.push("batchableSharePct");
    }

    const taskType = inferTaskType(avgInputTokens, avgOutputTokens);
    const qualityRequirement: QualityRequirement = "GOOD_ENOUGH";

    const notes: string[] = [`Imported from ${sourceFormat.toUpperCase()} CSV (${bucket.rawModel}).`];
    if (scaledToMonthly && observedDays !== null) {
      notes.push(`Scaled ${observedDays}-day export by ${(monthScaleFactor).toFixed(1)}x to a 30-day monthly rate.`);
    }
    if (!hasExplicitRequests) {
      notes.push("Request count estimated at ~1,500 input tokens/req because export omitted request counts.");
    }

    return {
      id: `csv-${Date.now()}-${index}`,
      label: `${bucket.model.displayName} (${formatTaskLabel(taskType)})`,
      provider: bucket.model.provider as ProviderId,
      modelId: bucket.model.id,
      requestsPerMonth,
      avgInputTokens,
      avgOutputTokens,
      taskType,
      qualityRequirement,
      repeatedPrefixSharePct,
      batchableSharePct,
      inferredFields,
      reasoningNote: notes.join(" ")
    };
  });

  return {
    lines,
    sourceFormat,
    rowCount: dataRows,
    observedDays,
    scaledToMonthly,
    warnings
  };
}

function resolveModelSpec(
  rawModel: string,
  catalogModels: ModelSpec[]
): { spec: ModelSpec; aliasMapped: boolean } | null {
  const cleaned = rawModel.trim().toLowerCase();
  const exact = catalogModels.find((m) => m.id.toLowerCase() === cleaned || m.displayName.toLowerCase() === cleaned);
  if (exact) {
    return { spec: exact, aliasMapped: false };
  }
  for (const rule of MODEL_ALIASES) {
    if (rule.match.test(cleaned)) {
      const target = catalogModels.find((m) => m.id === rule.modelId);
      if (target) {
        return { spec: target, aliasMapped: true };
      }
    }
  }
  return null;
}

function inferTaskType(avgInput: number, avgOutput: number): TaskType {
  if (avgOutput > 0 && avgOutput <= 220 && avgInput <= 2500) {
    return "CLASSIFICATION_EXTRACTION";
  }
  if (avgInput >= 3500 && avgOutput >= 600) {
    return "CODE_GENERATION";
  }
  if (avgInput >= 4500 && avgOutput < 500) {
    return "RAG_QA";
  }
  return "CHAT";
}

function formatTaskLabel(taskType: TaskType): string {
  switch (taskType) {
    case "CLASSIFICATION_EXTRACTION":
      return "Extraction / Tagging";
    case "CODE_GENERATION":
      return "Coding";
    case "RAG_QA":
      return "RAG / Q&A";
    case "SUMMARISATION":
      return "Summarisation";
    case "AGENTIC_MULTI_STEP":
      return "Agentic";
    default:
      return "Chat Workload";
  }
}

function computeObservedDays(dates: Set<string>): number | null {
  if (dates.size === 0) return null;
  if (dates.size === 1) return 1;
  const sorted = Array.from(dates).sort();
  const start = Date.parse(sorted[0] + "T00:00:00Z");
  const end = Date.parse(sorted[sorted.length - 1] + "T00:00:00Z");
  if (Number.isNaN(start) || Number.isNaN(end) || end < start) {
    return dates.size;
  }
  const spanDays = Math.round((end - start) / 86_400_000) + 1;
  return Math.max(dates.size, Math.min(31, spanDays));
}

function extractDateDay(value: string): string | null {
  const m = value.match(/(\d{4}-\d{2}-\d{2})/);
  return m ? m[1] : null;
}

function parseNonNegativeInt(raw: string | undefined): number {
  if (!raw) return 0;
  const cleaned = raw.replace(/[$,\s]/g, "");
  const n = Number(cleaned);
  return Number.isFinite(n) && n > 0 ? Math.round(n) : 0;
}

function normalizeHeader(h: string): string {
  return h
    .trim()
    .replace(/^\uFEFF/, "")
    .toLowerCase()
    .replace(/[\s-]+/g, "_");
}

function findCol(headers: string[], candidates: string[]): number {
  for (const c of candidates) {
    const idx = headers.indexOf(c);
    if (idx >= 0) return idx;
  }
  return -1;
}

export function parseCsvRows(input: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = "";
  let inQuotes = false;

  for (let i = 0; i < input.length; i++) {
    const ch = input[i];
    if (inQuotes) {
      if (ch === '"' && input[i + 1] === '"') {
        cell += '"';
        i++;
      } else if (ch === '"') {
        inQuotes = false;
      } else {
        cell += ch;
      }
      continue;
    }

    if (ch === '"') {
      inQuotes = true;
    } else if (ch === ",") {
      row.push(cell);
      cell = "";
    } else if (ch === "\r" && input[i + 1] === "\n") {
      row.push(cell);
      rows.push(row);
      row = [];
      cell = "";
      i++;
    } else if (ch === "\n") {
      row.push(cell);
      rows.push(row);
      row = [];
      cell = "";
    } else {
      cell += ch;
    }
  }

  if (cell.length > 0 || row.length > 0) {
    row.push(cell);
    rows.push(row);
  }
  return rows;
}
