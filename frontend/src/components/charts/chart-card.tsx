"use client";

import { Table2, BarChart3 } from "lucide-react";
import { useState, type ReactNode } from "react";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/states";

export interface ChartRow {
  label: string;
  value: number;
}

/** Card wrapper that always offers an accessible table view of the plotted data. */
export function ChartCard({
  title,
  description,
  rows,
  valueLabel,
  empty,
  children,
}: {
  title: string;
  description?: string;
  rows: ChartRow[];
  valueLabel: string;
  empty: boolean;
  children: ReactNode;
}) {
  const [table, setTable] = useState(false);
  return (
    <Card role="region" aria-label={title}>
      <CardHeader
        title={title}
        description={description}
        action={
          !empty && (
            <button
              onClick={() => setTable(!table)}
              aria-pressed={table}
              aria-label={table ? "Show chart" : "Show data table"}
              className="rounded p-1 text-faint hover:bg-surface-2 hover:text-text"
            >
              {table ? <BarChart3 className="size-4" /> : <Table2 className="size-4" />}
            </button>
          )
        }
      />
      <CardBody>
        {empty ? (
          <EmptyState title="No data yet" description="Run an analysis to populate this chart." />
        ) : table ? (
          <table className="w-full text-sm">
            <thead>
              <tr className="border-b border-border text-left text-xs text-muted">
                <th className="py-1.5 font-medium">Label</th>
                <th className="py-1.5 text-right font-medium">{valueLabel}</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((r) => (
                <tr key={r.label} className="border-b border-border last:border-0">
                  <td className="py-1.5 text-text">{r.label}</td>
                  <td className="py-1.5 text-right tabular-nums text-text">{r.value}</td>
                </tr>
              ))}
            </tbody>
          </table>
        ) : (
          children
        )}
      </CardBody>
    </Card>
  );
}

export function ChartTooltip({ active, label, payload, valueLabel }: { active?: boolean; label?: string | number; payload?: { value?: number | string }[]; valueLabel: string }) {
  if (!active || !payload?.length) return null;
  return (
    <div className="rounded-md border border-border bg-surface px-2.5 py-1.5 text-xs shadow-lg">
      <p className="text-muted">{label}</p>
      <p className="mt-0.5 font-medium tabular-nums text-text">
        {payload[0].value ?? "—"} <span className="font-normal text-muted">{valueLabel}</span>
      </p>
    </div>
  );
}
