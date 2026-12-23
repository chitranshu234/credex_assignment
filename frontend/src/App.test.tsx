import { describe, it, expect, beforeEach, vi } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import App from "./App";

describe("TokenTrim App", () => {
  beforeEach(() => {
    window.history.pushState({}, "", "/");
    localStorage.clear();
    vi.restoreAllMocks();
    vi.spyOn(globalThis, "fetch").mockRejectedValue(new Error("Offline test mode"));
    Element.prototype.scrollIntoView = vi.fn();
  });

  it("renders hero, plain-English intake, and workload builder with 6 providers", async () => {
    render(<App />);
    await waitFor(() => {
      expect(screen.getByText(/Cut your LLM API bill/i)).toBeInTheDocument();
    });
    expect(screen.getByLabelText(/Plain-English workload description/i)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: /Calculate savings breakdown/i })).toBeInTheDocument();
  });

  it("persists workload edits in localStorage across reload", async () => {
    const { unmount } = render(<App />);
    const labelInput = (await screen.findByLabelText(/Workload 1 label/i)) as HTMLInputElement;
    fireEvent.change(labelInput, { target: { value: "Persistent RAG Copilot" } });
    unmount();

    render(<App />);
    const reloadedInput = (await screen.findByLabelText(/Workload 1 label/i)) as HTMLInputElement;
    expect(reloadedInput.value).toBe("Persistent RAG Copilot");
  });

  it("switches to Model Rates tab and displays verified 6-provider pricing table", async () => {
    render(<App />);
    const ratesTab = await screen.findByRole("tab", { name: /Model Rates/i });
    fireEvent.click(ratesTab);
    expect(screen.getByText(/Verified Rate Card/i)).toBeInTheDocument();
    expect(screen.getByText(/GPT-6.3 Astra/i)).toBeInTheDocument();
  });

  it("loads the Lean Stack (<$50) preset into the workload builder", async () => {
    render(<App />);
    const leanBtn = await screen.findByRole("button", { name: /Lean Stack/i });
    fireEvent.click(leanBtn);
    const labelInput = (await screen.findByLabelText(/Workload 1 label/i)) as HTMLInputElement;
    expect(labelInput.value).toBe("Lean Ticket Classifier");
  });

  it("imports sample usage CSV into reviewed workload lines", async () => {
    render(<App />);
    const sampleCsvBtn = await screen.findByRole("button", { name: /Sample CSV/i });
    fireEvent.click(sampleCsvBtn);
    expect(await screen.findByText(/Imported 2 workload line\(s\) from OPENAI CSV/i)).toBeInTheDocument();
    const labelInput = (await screen.findByLabelText(/Workload 1 label/i)) as HTMLInputElement;
    expect(labelInput.value).toMatch(/GPT-6\.2 Sol/i);
  });

  it("clones a shared public report into the editable workload builder", async () => {
    window.history.pushState({}, "", "/r/demo123");
    vi.spyOn(globalThis, "fetch").mockImplementation(async (input) => {
      const url = String(input);
      if (url.includes("/api/reports/demo123")) {
        return new Response(
          JSON.stringify({
            slug: "demo123",
            shareUrl: "http://localhost:8080/r/demo123",
            ogImageUrl: "http://localhost:8080/og/demo123.png",
            createdAt: "2026-12-23T10:00:00Z",
            workload: {
              lines: [
                {
                  label: "Shared Copilot Line",
                  modelId: "gpt-6.3-astra",
                  requestsPerMonth: 50000,
                  avgInputTokens: 2000,
                  avgOutputTokens: 400,
                  taskType: "CHAT",
                  qualityRequirement: "GOOD_ENOUGH",
                  repeatedPrefixSharePct: 50,
                  batchableSharePct: 0
                }
              ]
            },
            summary: {
              totalCurrentMonthlyCostUsd: 1600,
              totalOptimizedMonthlyCostUsd: 400,
              totalMeterlineMonthlyCostUsd: 320,
              totalDirectMonthlySavingsUsd: 1200,
              totalDirectAnnualSavingsUsd: 14400,
              totalMeterlineIncrementalMonthlySavingsUsd: 80,
              totalWithMeterlineMonthlySavingsUsd: 1280,
              totalWithMeterlineAnnualSavingsUsd: 15360,
              directSavingsPct: 75,
              savingsTier: "HIGH_SAVINGS",
              headlineStatusMessage: "High-savings workload",
              leverOrderExplanation: "Sequential waterfall",
              committedCapacityNote: "20% off",
              aggregatedLevers: {
                modelDowngradeSavingsUsd: 900,
                routingSavingsUsd: 200,
                promptCachingSavingsUsd: 100,
                batchPricingSavingsUsd: 0,
                meterlineCommittedSavingsUsd: 80
              },
              lineResults: []
            }
          }),
          { status: 200, headers: { "Content-Type": "application/json" } }
        );
      }
      throw new Error("Offline test mode");
    });

    render(<App />);
    const cloneBtn = await screen.findByRole("button", { name: /Edit a copy in calculator/i });
    fireEvent.click(cloneBtn);

    const labelInput = (await screen.findByLabelText(/Workload 1 label/i)) as HTMLInputElement;
    expect(labelInput.value).toBe("Shared Copilot Line");
    expect(window.location.pathname).toBe("/");
  });
});
