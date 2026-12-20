import { useEffect, useState } from "react";
import { ArrowLeft, Layers, Shield, Zap } from "lucide-react";
import { apiClient } from "./api/client";
import { FALLBACK_CATALOG } from "./data/fallbackCatalog";
import { IntakePanel } from "./components/IntakePanel";
import { WorkloadBuilder } from "./components/WorkloadBuilder";
import { ResultsView } from "./components/ResultsView";
import { FaqSection } from "./components/FaqSection";
import type {
  AuditSummaryResult,
  CatalogResponse,
  LeadCaptureResponse,
  PublicReportResponse,
  WorkloadLineDraft
} from "./types";

const STORAGE_KEY = "tokentrim.workloadLines.v1";

const DEFAULT_LINES: WorkloadLineDraft[] = [
  {
    id: "default-1",
    label: "Customer Support Copilot",
    provider: "OPENAI",
    modelId: "gpt-6.3-astra",
    requestsPerMonth: 40000,
    avgInputTokens: 2800,
    avgOutputTokens: 500,
    taskType: "CHAT",
    qualityRequirement: "GOOD_ENOUGH",
    repeatedPrefixSharePct: 65,
    batchableSharePct: 0,
    inferredFields: []
  },
  {
    id: "default-2",
    label: "Nightly Ticket Tagger",
    provider: "ANTHROPIC",
    modelId: "claude-sonnet-5-5",
    requestsPerMonth: 200000,
    avgInputTokens: 1400,
    avgOutputTokens: 150,
    taskType: "CLASSIFICATION_EXTRACTION",
    qualityRequirement: "CHEAPEST_THAT_WORKS",
    repeatedPrefixSharePct: 45,
    batchableSharePct: 100,
    inferredFields: []
  }
];

function loadPersistedLines(): WorkloadLineDraft[] {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return DEFAULT_LINES;
    const parsed = JSON.parse(raw) as unknown;
    if (Array.isArray(parsed) && parsed.length > 0) {
      return parsed as WorkloadLineDraft[];
    }
  } catch {
    // ignore corrupted localStorage
  }
  return DEFAULT_LINES;
}

function getShareSlugFromPath(): string | null {
  const match = window.location.pathname.match(/^\/r\/([a-zA-Z0-9_-]+)\/?$/);
  return match ? match[1] : null;
}

export function App() {
  const [shareSlug, setShareSlug] = useState<string | null>(() => getShareSlugFromPath());
  const [catalog, setCatalog] = useState<CatalogResponse>(FALLBACK_CATALOG);
  const [aiAvailable, setAiAvailable] = useState(false);

  const [lines, setLines] = useState<WorkloadLineDraft[]>(loadPersistedLines);
  const [isParsing, setIsParsing] = useState(false);
  const [intakeBanner, setIntakeBanner] = useState<{ kind: "info" | "warning" | "success"; text: string } | null>(null);

  const [isCalculating, setIsCalculating] = useState(false);
  const [calcError, setCalcError] = useState<string | null>(null);
  const [summary, setSummary] = useState<AuditSummaryResult | null>(null);
  const [savedReport, setSavedReport] = useState<PublicReportResponse | null>(null);
  const [sharedReportLoading, setSharedReportLoading] = useState(false);
  const [sharedReportError, setSharedReportError] = useState<string | null>(null);

  // Persist form state across page reloads
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(lines));
    } catch {
      // ignore storage quota errors
    }
  }, [lines]);

  useEffect(() => {
    let active = true;
    apiClient
      .getCatalog()
      .then((res) => {
        if (active && res.models?.length > 0) {
          setCatalog(res);
        }
      })
      .catch(() => {
        // Fallback catalog already loaded
      });

    apiClient
      .getIntakeStatus()
      .then((res) => {
        if (active) {
          setAiAvailable(Boolean(res.aiAvailable));
        }
      })
      .catch(() => {
        if (active) setAiAvailable(false);
      });

    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!shareSlug) return;
    let active = true;
    setSharedReportLoading(true);
    setSharedReportError(null);
    apiClient
      .getPublicReport(shareSlug)
      .then((rep) => {
        if (active) {
          setSavedReport(rep);
          setSummary(rep.summary);
        }
      })
      .catch((err) => {
        if (active) {
          setSharedReportError(err instanceof Error ? err.message : "Could not load shared report.");
        }
      })
      .finally(() => {
        if (active) setSharedReportLoading(false);
      });
    return () => {
      active = false;
    };
  }, [shareSlug]);

  async function handleParseIntake(description: string) {
    setIsParsing(true);
    setIntakeBanner(null);
    try {
      const resp = await apiClient.parseIntake(description);
      if (resp.aiUsed && resp.lines.length > 0) {
        const mapped: WorkloadLineDraft[] = resp.lines.map((item, idx) => ({
          id: `ai-${Date.now()}-${idx}`,
          label: item.label,
          provider: item.provider,
          modelId: item.modelId,
          requestsPerMonth: item.requestsPerMonth,
          avgInputTokens: item.avgInputTokens,
          avgOutputTokens: item.avgOutputTokens,
          taskType: item.taskType,
          qualityRequirement: item.qualityRequirement,
          repeatedPrefixSharePct: item.repeatedPrefixSharePct,
          batchableSharePct: item.batchableSharePct,
          inferredFields: item.inferredFields ?? [],
          reasoningNote: item.reasoningNote
        }));
        setLines(mapped);
        setSummary(null);
        setSavedReport(null);
        setIntakeBanner({ kind: "success", text: resp.statusMessage });
      } else {
        setIntakeBanner({ kind: "warning", text: resp.statusMessage });
      }
    } catch (err) {
      setIntakeBanner({
        kind: "warning",
        text:
          err instanceof Error
            ? `${err.message} Falling back to manual form below.`
            : "AI intake unavailable. Falling back to manual form below."
      });
    } finally {
      setIsParsing(false);
    }
  }

  async function handleCalculate() {
    setIsCalculating(true);
    setCalcError(null);
    setSavedReport(null);
    try {
      const res = await apiClient.calculateAudit(lines);
      setSummary(res);
    } catch (err) {
      setCalcError(err instanceof Error ? err.message : "Calculation failed. Check your workload fields.");
    } finally {
      setIsCalculating(false);
    }
  }

  async function handleGenerateShareLink(): Promise<PublicReportResponse | null> {
    try {
      const rep = await apiClient.createReport(lines);
      setSavedReport(rep);
      setSummary(rep.summary);
      return rep;
    } catch (err) {
      setCalcError(err instanceof Error ? err.message : "Could not generate shareable report.");
      return null;
    }
  }

  async function handleSaveLead(payload: {
    reportSlug: string;
    email: string;
    companyName?: string;
    roleTitle?: string;
    spendBand?: string;
    alertOnly: boolean;
  }): Promise<LeadCaptureResponse> {
    return apiClient.captureLead(payload);
  }

  function returnToCalculator() {
    window.history.pushState({}, "", "/");
    setShareSlug(null);
    setSavedReport(null);
    setSummary(null);
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-4 py-3.5 sm:px-6">
          <a
            href="/"
            onClick={(e) => {
              if (shareSlug) {
                e.preventDefault();
                returnToCalculator();
              }
            }}
            className="flex items-center gap-2.5 font-semibold tracking-tight text-slate-900"
          >
            <span className="inline-flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-600 text-sm font-bold text-white">
              TT
            </span>
            <span>
              TokenTrim{" "}
              <span className="text-xs font-normal text-slate-500">by Meterline</span>
            </span>
          </a>

          <div className="flex items-center gap-4 text-xs text-slate-600">
            <span className="hidden sm:inline">Pricing verified {catalog.pricingCheckedDate}</span>
            <a
              href="#faq-heading"
              className="font-medium text-slate-700 hover:text-slate-900"
            >
              FAQ &amp; Sources
            </a>
          </div>
        </div>
      </header>

      <main className="mx-auto max-w-5xl space-y-6 px-4 py-6 sm:px-6 sm:py-10">
        {shareSlug ? (
          <div className="space-y-5">
            <button
              type="button"
              onClick={returnToCalculator}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50"
            >
              <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
              Run your own audit
            </button>

            {sharedReportLoading && (
              <div className="rounded-2xl border border-slate-200 bg-white p-8 text-center text-sm text-slate-600">
                Loading public audit snapshot...
              </div>
            )}

            {sharedReportError && (
              <div role="alert" className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-sm text-rose-900">
                {sharedReportError}
              </div>
            )}

            {summary && (
              <ResultsView
                summary={summary}
                savedReport={savedReport}
                isPublicView={true}
                onGenerateShareLink={handleGenerateShareLink}
                onSaveLead={handleSaveLead}
              />
            )}
          </div>
        ) : (
          <>
            {/* Hero */}
            <section className="space-y-3">
              <div className="inline-flex items-center gap-2 rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-900">
                <span>6 Providers · 20+ Current Models · Zero Double-Counting</span>
              </div>
              <h1 className="text-3xl font-bold tracking-tight text-slate-900 sm:text-4xl">
                Cut your LLM API bill without hurting output quality.
              </h1>
              <p className="max-w-2xl text-base text-slate-600">
                Describe your workload or enter token volumes directly. Get a defensible breakdown across model
                downgrades, smart routing, prompt caching, and batch pricing before ever sharing an email.
              </p>

              <div className="grid grid-cols-1 gap-3 pt-1 sm:grid-cols-3">
                <div className="flex items-center gap-2.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs text-slate-700">
                  <Zap className="h-4 w-4 shrink-0 text-emerald-600" aria-hidden="true" />
                  <span>Deterministic math from official Dec 2026 rate cards</span>
                </div>
                <div className="flex items-center gap-2.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs text-slate-700">
                  <Layers className="h-4 w-4 shrink-0 text-sky-600" aria-hidden="true" />
                  <span>Benchmark-tiered recommendations across 6 task types</span>
                </div>
                <div className="flex items-center gap-2.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-xs text-slate-700">
                  <Shield className="h-4 w-4 shrink-0 text-violet-600" aria-hidden="true" />
                  <span>No login required · Private company/email stripped on share</span>
                </div>
              </div>
            </section>

            <IntakePanel
              aiAvailable={aiAvailable}
              isParsing={isParsing}
              statusBanner={intakeBanner}
              onParse={handleParseIntake}
              onJumpToManual={() => {
                document.getElementById("workload-builder")?.scrollIntoView({ behavior: "smooth" });
              }}
            />

            <WorkloadBuilder
              catalog={catalog}
              lines={lines}
              isCalculating={isCalculating}
              errorMessage={calcError}
              onChangeLines={(next) => {
                setLines(next);
                setSavedReport(null);
              }}
              onCalculate={handleCalculate}
              onResetDefaults={() => {
                setLines(DEFAULT_LINES);
                setSummary(null);
                setSavedReport(null);
                setIntakeBanner(null);
              }}
            />

            {summary && (
              <ResultsView
                summary={summary}
                savedReport={savedReport}
                isPublicView={false}
                onGenerateShareLink={handleGenerateShareLink}
                onSaveLead={handleSaveLead}
              />
            )}

            <FaqSection />
          </>
        )}
      </main>

      <footer className="border-t border-slate-200 bg-white py-6 text-center text-xs text-slate-500">
        <div className="mx-auto max-w-5xl px-4">
          TokenTrim by Meterline (fictional company assignment build) · Deterministic pricing engine · MIT / Portfolio build
        </div>
      </footer>
    </div>
  );
}

export default App;
