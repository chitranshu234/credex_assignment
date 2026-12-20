import { useEffect, useLayoutEffect, useRef, useState } from "react";
import { ArrowLeft, ArrowRight, Calculator, Database, LineChart } from "lucide-react";
import { apiClient } from "./api/client";
import { FALLBACK_CATALOG } from "./data/fallbackCatalog";
import { BrandMark, SkyBackdrop } from "./components/SkyBackdrop";
import { IntakePanel } from "./components/IntakePanel";
import { WorkloadBuilder } from "./components/WorkloadBuilder";
import { ResultsView } from "./components/ResultsView";
import { CatalogTable } from "./components/CatalogTable";
import { HowItWorks } from "./components/HowItWorks";
import { FaqSection } from "./components/FaqSection";
import { formatUsd } from "./utils/format";
import type {
  AuditSummaryResult,
  CatalogResponse,
  LeadCaptureResponse,
  PublicReportResponse,
  WorkloadLineDraft
} from "./types";

const STORAGE_KEY = "tokentrim.workloadLines.v1";

type WorkspaceTab = "builder" | "results" | "catalog";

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
  const rootRef = useRef<HTMLDivElement | null>(null);
  const stageRef = useRef<HTMLDivElement | null>(null);
  const tabsRef = useRef<HTMLDivElement | null>(null);

  const [shareSlug, setShareSlug] = useState<string | null>(() => getShareSlugFromPath());
  const [activeTab, setActiveTab] = useState<WorkspaceTab>("builder");
  const [scrolled, setScrolled] = useState(false);
  const [pill, setPill] = useState({ left: 4, width: 120 });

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

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(lines));
    } catch {
      // ignore storage quota errors
    }
  }, [lines]);

  // Subtle orbit parallax and stage tilt straightening on scroll
  useEffect(() => {
    const reduced =
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    let raf = 0;

    const update = () => {
      raf = 0;
      const root = rootRef.current;
      const y = window.scrollY || 0;
      setScrolled(y > 8);
      if (root && !reduced) {
        root.style.setProperty("--tt-sy", String(y));
      }
      const stage = stageRef.current;
      if (stage) {
        if (reduced) {
          stage.style.setProperty("--t", "0");
        } else {
          const vh = window.innerHeight || 800;
          const top = stage.getBoundingClientRect().top;
          const tilt = Math.min(1, Math.max(0, (top - vh * 0.16) / (vh * 0.72)));
          stage.style.setProperty("--t", tilt.toFixed(4));
        }
      }
    };

    const onScroll = () => {
      if (!raf) raf = requestAnimationFrame(update);
    };
    update();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll);
    return () => {
      cancelAnimationFrame(raf);
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
    };
  }, []);

  useLayoutEffect(() => {
    const measure = () => {
      const activeBtn = tabsRef.current?.querySelector('[aria-selected="true"]') as HTMLElement | null;
      if (activeBtn) {
        setPill({ left: activeBtn.offsetLeft, width: activeBtn.offsetWidth });
      }
    };
    measure();
    window.addEventListener("resize", measure);
    return () => window.removeEventListener("resize", measure);
  }, [activeTab, summary]);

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
        if (active) setAiAvailable(Boolean(res.aiAvailable));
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
      setActiveTab("results");
      stageRef.current?.scrollIntoView({ behavior: "smooth", block: "start" });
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
    setActiveTab("builder");
  }

  const badgeStops = ["Plain English", "Deterministic Math", "Verified Savings"];

  return (
    <div ref={rootRef} className="tt-root">
      <SkyBackdrop />

      {/* Sticky glass nav */}
      <nav className="tt-nav" data-scrolled={scrolled} aria-label="Main">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-4 px-4 sm:px-6">
          <a
            href="/"
            onClick={(e) => {
              if (shareSlug) {
                e.preventDefault();
                returnToCalculator();
              }
            }}
            className="flex items-center gap-2.5"
          >
            <BrandMark size={30} />
            <span className="flex flex-col leading-none">
              <span className="text-sm font-semibold uppercase tracking-[0.14em] text-emerald-950">
                TokenTrim
              </span>
              <span className="mt-1 text-[9px] font-medium uppercase tracking-[0.34em] text-emerald-900/75">
                by Meterline
              </span>
            </span>
          </a>

          <div className="hidden items-center gap-1 md:flex">
            <a
              href="#workspace"
              className="rounded-full px-3.5 py-1.5 text-sm font-medium text-emerald-950/85 transition hover:bg-white/60"
            >
              Calculator
            </a>
            <a
              href="#how"
              className="rounded-full px-3.5 py-1.5 text-sm font-medium text-emerald-950/85 transition hover:bg-white/60"
            >
              How it works
            </a>
            <a
              href="#workspace"
              onClick={() => setActiveTab("catalog")}
              className="rounded-full px-3.5 py-1.5 text-sm font-medium text-emerald-950/85 transition hover:bg-white/60"
            >
              Rate card
            </a>
            <a
              href="#faq"
              className="rounded-full px-3.5 py-1.5 text-sm font-medium text-emerald-950/85 transition hover:bg-white/60"
            >
              FAQ
            </a>
          </div>

          <div className="flex items-center gap-3">
            <span className="hidden text-xs font-medium text-emerald-900/75 lg:inline">
              Verified {catalog.pricingCheckedDate}
            </span>
            <a
              href="#workspace"
              onClick={() => {
                if (shareSlug) returnToCalculator();
                setActiveTab("builder");
              }}
              className="inline-flex h-9 items-center gap-1.5 rounded-full bg-emerald-950 px-4 text-xs font-semibold text-white shadow-sm transition hover:bg-emerald-900 sm:text-sm"
            >
              Start audit
              <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </div>
        </div>
      </nav>

      {/* Hero + vertical rails */}
      <header className="relative">
        <div className="tt-rails" aria-hidden="true">
          <i />
          <i />
        </div>

        {!shareSlug && (
          <div className="relative z-10 mx-auto max-w-4xl px-4 pb-10 pt-10 text-center sm:px-6 sm:pt-14">
            <div className="inline-flex flex-wrap items-center justify-center gap-2 rounded-full border border-emerald-900/12 bg-white/65 px-4 py-1.5 text-xs font-medium text-emerald-950 backdrop-blur-sm">
              {badgeStops.map((stop, idx) => (
                <span key={stop} className="inline-flex items-center gap-2">
                  {idx > 0 && <ArrowRight className="h-3 w-3 text-emerald-700" aria-hidden="true" />}
                  {stop}
                </span>
              ))}
            </div>

            <h1 className="mx-auto mt-6 max-w-2xl text-4xl font-medium tracking-[-0.035em] text-emerald-950 sm:text-5xl sm:leading-[1.06]">
              Cut your LLM API bill without hurting output quality.
            </h1>

            <p className="mx-auto mt-4 max-w-xl text-base leading-relaxed text-emerald-900/85">
              Describe your workload or enter token counts to uncover benchmark-matched downgrades, routing, caching,
              and batch savings in 60 seconds without signing up.
            </p>

            <div className="mt-7 flex flex-wrap items-center justify-center gap-3">
              <a
                href="#workspace"
                onClick={() => setActiveTab("builder")}
                className="inline-flex h-12 items-center gap-2 rounded-full bg-emerald-950 px-7 text-sm font-semibold text-white shadow-md transition hover:bg-emerald-900"
              >
                Audit your stack
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </a>
              <a
                href="#how"
                className="inline-flex h-12 items-center rounded-full border border-emerald-900/15 bg-white/65 px-6 text-sm font-medium text-emerald-950 backdrop-blur-sm transition hover:bg-white/90"
              >
                See how it works
              </a>
            </div>
          </div>
        )}

        {/* Interactive frosted-glass product stage */}
        <div id="workspace" className="tt-stage mx-auto max-w-5xl px-4 pb-6 pt-2 sm:px-6">
          <div ref={stageRef} className="tt-app-shell">
            {/* App window top bar */}
            <div className="flex flex-wrap items-center justify-between gap-3 border-b border-emerald-900/10 bg-white/55 px-4 py-3 sm:px-5">
              <div className="flex items-center gap-2">
                <BrandMark size={24} />
                <span className="text-xs font-semibold uppercase tracking-wider text-emerald-950">
                  {shareSlug ? "Public Report" : "Cost Workspace"}
                </span>
              </div>

              {!shareSlug && (
                <div ref={tabsRef} role="tablist" aria-label="Workspace views" className="tt-tab-rail">
                  <i className="tt-tab-pill" style={{ left: pill.left, width: pill.width }} aria-hidden="true" />
                  <button
                    type="button"
                    role="tab"
                    aria-selected={activeTab === "builder"}
                    onClick={() => setActiveTab("builder")}
                    className={`relative z-10 inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-medium transition ${
                      activeTab === "builder" ? "text-emerald-950" : "text-emerald-900/75 hover:text-emerald-950"
                    }`}
                  >
                    <Calculator className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>Workload Builder</span>
                  </button>

                  <button
                    type="button"
                    role="tab"
                    aria-selected={activeTab === "results"}
                    onClick={() => setActiveTab("results")}
                    className={`relative z-10 inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-medium transition ${
                      activeTab === "results" ? "text-emerald-950" : "text-emerald-900/75 hover:text-emerald-950"
                    }`}
                  >
                    <LineChart className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>Audit Results</span>
                    {summary && (
                      <span className="rounded-full bg-emerald-100 px-1.5 py-0.5 text-[10px] font-semibold text-emerald-900 tabular-nums">
                        -{formatUsd(summary.totalDirectMonthlySavingsUsd)}
                      </span>
                    )}
                  </button>

                  <button
                    type="button"
                    role="tab"
                    aria-selected={activeTab === "catalog"}
                    onClick={() => setActiveTab("catalog")}
                    className={`relative z-10 inline-flex items-center gap-1.5 rounded-full px-3.5 py-1.5 text-xs font-medium transition ${
                      activeTab === "catalog" ? "text-emerald-950" : "text-emerald-900/75 hover:text-emerald-950"
                    }`}
                  >
                    <Database className="h-3.5 w-3.5" aria-hidden="true" />
                    <span>Model Rates</span>
                  </button>
                </div>
              )}

              <div className="hidden items-center gap-2 text-xs text-emerald-900/80 sm:flex">
                <span className="inline-flex items-center rounded-full bg-emerald-900/5 px-2.5 py-1 font-medium">
                  6 Providers · Zero login
                </span>
              </div>
            </div>

            {/* App workspace body */}
            <div className="p-4 sm:p-6">
              {shareSlug ? (
                <div className="space-y-5">
                  <button
                    type="button"
                    onClick={returnToCalculator}
                    className="inline-flex items-center gap-1.5 rounded-full border border-emerald-900/15 bg-white px-3.5 py-1.5 text-xs font-medium text-emerald-950 hover:bg-emerald-50"
                  >
                    <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
                    Run your own audit
                  </button>

                  {sharedReportLoading && (
                    <div className="rounded-2xl border border-emerald-900/10 bg-white/80 p-8 text-center text-sm text-emerald-900">
                      Loading public audit snapshot...
                    </div>
                  )}

                  {sharedReportError && (
                    <div role="alert" className="rounded-2xl border border-rose-300 bg-rose-50 p-6 text-sm text-rose-900">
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
                  {activeTab === "builder" && (
                    <div className="space-y-5">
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
                    </div>
                  )}

                  {activeTab === "results" && (
                    <div>
                      {summary ? (
                        <ResultsView
                          summary={summary}
                          savedReport={savedReport}
                          isPublicView={false}
                          onGenerateShareLink={handleGenerateShareLink}
                          onSaveLead={handleSaveLead}
                        />
                      ) : (
                        <div className="rounded-2xl border border-emerald-900/12 bg-white/75 p-10 text-center">
                          <p className="text-sm font-medium text-emerald-950">
                            No audit calculated yet.
                          </p>
                          <p className="mt-1 text-xs text-emerald-900/75">
                            Add or review your workload lines and click Calculate savings breakdown.
                          </p>
                          <button
                            type="button"
                            onClick={() => setActiveTab("builder")}
                            className="mt-4 inline-flex items-center gap-1.5 rounded-full bg-emerald-950 px-5 py-2 text-xs font-semibold text-white hover:bg-emerald-900"
                          >
                            Go to Workload Builder
                          </button>
                        </div>
                      )}
                    </div>
                  )}

                  {activeTab === "catalog" && <CatalogTable catalog={catalog} />}
                </>
              )}
            </div>
          </div>
        </div>
      </header>

      <main>
        {!shareSlug && <HowItWorks />}
        <FaqSection />
      </main>

      {/* Atmospheric wordmark footer */}
      <footer className="border-t border-emerald-900/12 pt-10">
        <div className="mx-auto max-w-5xl px-4 sm:px-6">
          <div className="flex flex-wrap items-center justify-between gap-4 text-xs text-emerald-900/80">
            <div className="flex items-center gap-2.5">
              <BrandMark size={26} />
              <span className="font-semibold text-emerald-950">TokenTrim by Meterline</span>
            </div>
            <span>Deterministic LLM cost optimizer · Verified Dec 2026 official rate cards</span>
          </div>

          <div className="tt-wordmark mt-6" aria-hidden="true">
            <svg viewBox="0 0 1200 220" preserveAspectRatio="xMidYMin meet" className="h-auto w-full">
              <text x="600" y="195" textAnchor="middle" fontSize="240" textLength="1120" lengthAdjust="spacingAndGlyphs">
                tokentrim
              </text>
              <path d="M-20 210 Q600 45 1220 210" fill="none" stroke="rgba(16, 70, 50, 0.25)" />
            </svg>
          </div>

          <div className="flex flex-wrap justify-between gap-3 border-t border-emerald-900/10 py-5 text-xs text-emerald-900/75">
            <span>© {new Date().getFullYear()} TokenTrim · Meterline assignment build</span>
            <span>Zero secrets in client · Public links strip email &amp; company</span>
          </div>
        </div>
      </footer>
    </div>
  );
}

export default App;
