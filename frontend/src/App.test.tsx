import { describe, it, expect, beforeEach, vi } from "vitest";
import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import App from "./App";

describe("TokenTrim App", () => {
  beforeEach(() => {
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
});
