import type {
  AuditSummaryResult,
  CatalogResponse,
  IntakeParseResponse,
  IntakeStatusResponse,
  LeadCaptureRequest,
  LeadCaptureResponse,
  PublicReportResponse,
  WorkloadLineDraft
} from "../types";

const API_BASE = (import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/$/, "");

async function requestJson<T>(path: string, init?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...(init?.headers ?? {})
    }
  });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const errBody = (await res.json()) as { message?: string };
      if (errBody.message) {
        message = errBody.message;
      }
    } catch {
      // ignore non-JSON error bodies
    }
    throw new Error(message);
  }
  return (await res.json()) as T;
}

function toAuditPayload(lines: WorkloadLineDraft[]) {
  return {
    lines: lines.map((l) => ({
      label: l.label.trim() || "Untitled workload",
      modelId: l.modelId,
      requestsPerMonth: Number(l.requestsPerMonth),
      avgInputTokens: Number(l.avgInputTokens),
      avgOutputTokens: Number(l.avgOutputTokens),
      taskType: l.taskType,
      qualityRequirement: l.qualityRequirement,
      repeatedPrefixSharePct: Number(l.repeatedPrefixSharePct),
      batchableSharePct: Number(l.batchableSharePct)
    }))
  };
}

export const apiClient = {
  getCatalog: () => requestJson<CatalogResponse>("/api/catalog"),
  getIntakeStatus: () => requestJson<IntakeStatusResponse>("/api/intake/status"),
  parseIntake: (description: string) =>
    requestJson<IntakeParseResponse>("/api/intake/parse", {
      method: "POST",
      body: JSON.stringify({ description })
    }),
  calculateAudit: (lines: WorkloadLineDraft[]) =>
    requestJson<AuditSummaryResult>("/api/audit/calculate", {
      method: "POST",
      body: JSON.stringify(toAuditPayload(lines))
    }),
  createReport: (lines: WorkloadLineDraft[]) =>
    requestJson<PublicReportResponse>("/api/reports", {
      method: "POST",
      body: JSON.stringify(toAuditPayload(lines))
    }),
  getPublicReport: (slug: string) =>
    requestJson<PublicReportResponse>(`/api/reports/${encodeURIComponent(slug)}`),
  captureLead: (payload: LeadCaptureRequest) =>
    requestJson<LeadCaptureResponse>("/api/leads", {
      method: "POST",
      body: JSON.stringify(payload)
    })
};
