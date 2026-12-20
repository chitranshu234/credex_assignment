import React from "react";
import type { LeverBreakdown } from "../types";
import { formatUsd } from "../utils/format";

interface LeverChartProps {
  levers: LeverBreakdown;
  totalCurrentMonthlyCostUsd: number;
}

export const LeverChart: React.FC<LeverChartProps> = ({ levers, totalCurrentMonthlyCostUsd }) => {
  const items = [
    {
      key: "downgrade",
      label: "Model Downgrade",
      amount: levers.modelDowngradeSavingsUsd,
      color: "#059669",
      dotClass: "bg-emerald-600",
      desc: "Right-sizing to the cheapest benchmark-qualified model"
    },
    {
      key: "routing",
      label: "Smart Routing",
      amount: levers.routingSavingsUsd,
      color: "#0284c7",
      dotClass: "bg-sky-600",
      desc: "Sending routine requests to a smaller companion model"
    },
    {
      key: "caching",
      label: "Prompt Caching",
      amount: levers.promptCachingSavingsUsd,
      color: "#7c3aed",
      dotClass: "bg-violet-600",
      desc: "Caching repeated system prompts & context on selected models"
    },
    {
      key: "batch",
      label: "Batch Pricing",
      amount: levers.batchPricingSavingsUsd,
      color: "#d97706",
      dotClass: "bg-amber-600",
      desc: "50% off async/24h-tolerant requests"
    }
  ];

  const totalDirect = items.reduce((acc, item) => acc + item.amount, 0);
  const maxBar = Math.max(totalDirect, ...items.map((i) => i.amount), 1);

  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm">
      <div className="flex flex-wrap items-baseline justify-between gap-2">
        <div>
          <h3 className="text-base font-semibold text-slate-900">
            Savings contribution by optimization lever
          </h3>
          <p className="text-xs text-slate-600">
            Applied sequentially (Downgrade → Routing → Caching → Batch) so zero savings are double-counted.
          </p>
        </div>
        <span className="text-xs font-medium text-slate-600 tabular-nums">
          Direct savings: {formatUsd(totalDirect, true)}/mo (
          {totalCurrentMonthlyCostUsd > 0
            ? `${((totalDirect / totalCurrentMonthlyCostUsd) * 100).toFixed(1)}%`
            : "0.0%"}
          )
        </span>
      </div>

      {/* Horizontal proportional stacked SVG bar */}
      <div className="mt-4">
        <svg
          role="img"
          aria-label="Stacked bar chart showing monthly savings per lever"
          viewBox="0 0 800 36"
          className="h-7 w-full overflow-hidden rounded-lg bg-slate-100"
        >
          {(() => {
            let xCursor = 0;
            return items.map((item) => {
              const width = totalDirect > 0 ? (item.amount / totalDirect) * 800 : 0;
              const rect =
                width > 0 ? (
                  <rect
                    key={item.key}
                    x={xCursor}
                    y={0}
                    width={Math.max(width, 2)}
                    height={36}
                    fill={item.color}
                  >
                    <title>
                      {item.label}: {formatUsd(item.amount, true)}/mo
                    </title>
                  </rect>
                ) : null;
              xCursor += width;
              return rect;
            });
          })()}
        </svg>
      </div>

      <div className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2">
        {items.map((item) => {
          const share = totalDirect > 0 ? (item.amount / totalDirect) * 100 : 0;
          const barPct = (item.amount / maxBar) * 100;
          return (
            <div key={item.key} className="rounded-xl border border-slate-100 bg-slate-50/70 p-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2">
                  <span className={`h-2.5 w-2.5 rounded-full ${item.dotClass}`} aria-hidden="true" />
                  <span className="text-sm font-medium text-slate-900">{item.label}</span>
                </div>
                <span className="text-sm font-semibold tabular-nums text-slate-900">
                  {formatUsd(item.amount, true)}/mo
                </span>
              </div>
              <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-slate-200">
                <div
                  className="h-full rounded-full transition-all"
                  style={{ width: `${Math.min(100, barPct)}%`, backgroundColor: item.color }}
                />
              </div>
              <div className="mt-1.5 flex items-center justify-between text-[11px] text-slate-500">
                <span>{item.desc}</span>
                <span className="tabular-nums font-medium">{share.toFixed(0)}%</span>
              </div>
            </div>
          );
        })}
      </div>

      <div className="mt-4 flex flex-wrap items-center justify-between gap-2 rounded-xl border border-emerald-200/80 bg-emerald-50/60 px-3.5 py-2.5 text-xs text-emerald-950">
        <span>
          <strong>Meterline Committed Capacity (+20% off optimized list):</strong> adds{" "}
          <strong className="tabular-nums">
            +{formatUsd(levers.meterlineCommittedSavingsUsd, true)}/mo
          </strong>{" "}
          on top of direct self-serve optimizations.
        </span>
      </div>
    </div>
  );
};
