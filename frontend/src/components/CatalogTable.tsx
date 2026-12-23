import { useMemo, useState } from "react";
import { ExternalLink, Search } from "lucide-react";
import type { CatalogResponse, ProviderId } from "../types";

interface CatalogTableProps {
  catalog: CatalogResponse;
}

export function CatalogTable({ catalog }: CatalogTableProps) {
  const [providerFilter, setProviderFilter] = useState<ProviderId | "ALL">("ALL");
  const [search, setSearch] = useState("");

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return catalog.models.filter((m) => {
      if (providerFilter !== "ALL" && m.provider !== providerFilter) return false;
      if (!q) return true;
      return (
        m.displayName.toLowerCase().includes(q) ||
        m.id.toLowerCase().includes(q) ||
        m.benchmarkNotes.toLowerCase().includes(q)
      );
    });
  }, [catalog.models, providerFilter, search]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-emerald-950">
            Verified Rate Card ({catalog.models.length} models · 6 providers)
          </h2>
          <p className="text-xs text-emerald-900">
            Checked {catalog.pricingCheckedDate} directly from official provider pricing pages.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <div className="relative">
            <Search className="pointer-events-none absolute left-2.5 top-2.5 h-3.5 w-3.5 text-emerald-800/60" aria-hidden="true" />
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Filter models..."
              aria-label="Filter model rate card"
              className="rounded-full border border-emerald-900/15 bg-white/80 py-1.5 pl-8 pr-3 text-xs text-emerald-950 placeholder:text-emerald-800/50 focus:border-emerald-700 focus:outline-none"
            />
          </div>
        </div>
      </div>

      <div className="flex flex-wrap gap-1.5" role="group" aria-label="Filter by provider">
        <button
          type="button"
          onClick={() => setProviderFilter("ALL")}
          className={`rounded-full px-3 py-1 text-xs font-medium transition ${
            providerFilter === "ALL"
              ? "bg-emerald-950 text-white"
              : "border border-emerald-900/15 bg-white/70 text-emerald-900 hover:bg-white"
          }`}
        >
          All providers
        </button>
        {catalog.providers.map((p) => (
          <button
            key={p.value}
            type="button"
            onClick={() => setProviderFilter(p.value as ProviderId)}
            className={`rounded-full px-3 py-1 text-xs font-medium transition ${
              providerFilter === p.value
                ? "bg-emerald-950 text-white"
                : "border border-emerald-900/15 bg-white/70 text-emerald-900 hover:bg-white"
            }`}
          >
            {p.label}
          </button>
        ))}
      </div>

      <div className="overflow-x-auto rounded-xl border border-emerald-900/12 bg-white/75">
        <table className="w-full min-w-[680px] border-collapse text-left text-xs">
          <thead>
            <tr className="border-b border-emerald-900/10 text-[11px] uppercase tracking-wider text-emerald-900">
              <th className="px-3.5 py-2.5 font-medium">Model</th>
              <th className="px-3 py-2.5 font-medium">Tier</th>
              <th className="px-3 py-2.5 font-medium">Input / 1M</th>
              <th className="px-3 py-2.5 font-medium">Output / 1M</th>
              <th className="px-3 py-2.5 font-medium">Cache Read</th>
              <th className="px-3 py-2.5 font-medium">AA v5.1</th>
              <th className="px-3.5 py-2.5 font-medium text-right">Source</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-emerald-900/10">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={7} className="px-4 py-6 text-center text-xs text-emerald-900">
                  No models match &ldquo;{search}&rdquo;.{" "}
                  <button
                    type="button"
                    onClick={() => {
                      setSearch("");
                      setProviderFilter("ALL");
                    }}
                    className="ml-1 font-semibold underline hover:text-emerald-950"
                  >
                    Clear filters
                  </button>
                </td>
              </tr>
            ) : (
              filtered.map((m) => (
                <tr key={m.id} className="hover:bg-emerald-50/70">
                  <td className="px-3.5 py-2.5">
                    <div className="font-semibold text-emerald-950">{m.displayName}</div>
                    <div className="font-mono text-[11px] text-emerald-900">{m.id}</div>
                  </td>
                  <td className="px-3 py-2.5">
                    <span className="rounded-full bg-emerald-100/90 px-2 py-0.5 text-[11px] font-medium text-emerald-950">
                      {m.tier}
                    </span>
                  </td>
                  <td className="px-3 py-2.5 font-mono tabular-nums text-emerald-950">${m.inputPer1M.toFixed(2)}</td>
                  <td className="px-3 py-2.5 font-mono tabular-nums text-emerald-950">${m.outputPer1M.toFixed(2)}</td>
                  <td className="px-3 py-2.5 font-mono tabular-nums text-emerald-950">
                    {m.supportsCaching ? `$${m.cacheReadPer1M}` : "—"}
                  </td>
                  <td className="px-3 py-2.5 font-mono tabular-nums text-emerald-950">{m.intelligenceIndexScore}</td>
                  <td className="px-3.5 py-2.5 text-right">
                    <a
                      href={m.pricingUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1 font-medium text-emerald-900 hover:text-emerald-950 hover:underline"
                    >
                      Rate card <ExternalLink className="h-3 w-3" aria-hidden="true" />
                    </a>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
