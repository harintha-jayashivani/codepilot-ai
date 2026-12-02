"use client";

import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { ChartCard, ChartTooltip, type ChartRow } from "./chart-card";

/** Horizontal single-series bar chart for magnitude comparison across categories. */
export function BarListChart({ title, description, rows, valueLabel }: { title: string; description?: string; rows: ChartRow[]; valueLabel: string }) {
  const empty = rows.every((r) => r.value === 0);
  const height = Math.max(120, rows.length * 30 + 20);
  return (
    <ChartCard title={title} description={description} rows={rows} valueLabel={valueLabel} empty={empty}>
      <div style={{ height }} role="img" aria-label={`${title}: ${rows.map((r) => `${r.label} ${r.value}`).join(", ")}`}>
        <ResponsiveContainer width="100%" height="100%">
          <BarChart data={rows} layout="vertical" margin={{ top: 0, right: 16, bottom: 0, left: 0 }} barCategoryGap={8}>
            <CartesianGrid horizontal={false} stroke="var(--chart-grid)" />
            <XAxis type="number" allowDecimals={false} tick={{ fill: "var(--text-faint)", fontSize: 11 }} axisLine={false} tickLine={false} />
            <YAxis type="category" dataKey="label" width={130} tick={{ fill: "var(--text-muted)", fontSize: 12 }} axisLine={false} tickLine={false} />
            <Tooltip cursor={{ fill: "var(--surface-2)" }} content={<ChartTooltip valueLabel={valueLabel} />} />
            <Bar dataKey="value" fill="var(--series-1)" radius={[0, 4, 4, 0]} maxBarSize={18} isAnimationActive={false} />
          </BarChart>
        </ResponsiveContainer>
      </div>
    </ChartCard>
  );
}
