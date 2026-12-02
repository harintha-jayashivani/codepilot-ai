"use client";

import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";
import { ChartCard, ChartTooltip } from "./chart-card";

export interface TrendPoint {
  date: string;
  value: number | null;
}

function shortDate(iso: string) {
  return new Date(iso + "T00:00:00Z").toLocaleDateString(undefined, { month: "short", day: "numeric", timeZone: "UTC" });
}

/** Single-series time trend (one y-axis only). */
export function TrendChart({ title, description, points, valueLabel, domain }: { title: string; description?: string; points: TrendPoint[]; valueLabel: string; domain?: [number, number] }) {
  const data = points.map((p) => ({ label: shortDate(p.date), value: p.value }));
  const empty = points.every((p) => !p.value);
  return (
    <ChartCard
      title={title}
      description={description}
      valueLabel={valueLabel}
      empty={empty}
      rows={data.filter((d) => d.value !== null).map((d) => ({ label: d.label, value: d.value as number }))}
    >
      <div className="h-56" role="img" aria-label={`${title} over ${points.length} days`}>
        <ResponsiveContainer width="100%" height="100%">
          <AreaChart data={data} margin={{ top: 8, right: 8, bottom: 0, left: -16 }}>
            <defs>
              <linearGradient id={`fill-${title.replace(/\W/g, "")}`} x1="0" y1="0" x2="0" y2="1">
                <stop offset="0%" stopColor="var(--series-1)" stopOpacity={0.25} />
                <stop offset="100%" stopColor="var(--series-1)" stopOpacity={0} />
              </linearGradient>
            </defs>
            <CartesianGrid vertical={false} stroke="var(--chart-grid)" />
            <XAxis dataKey="label" tick={{ fill: "var(--text-faint)", fontSize: 11 }} axisLine={false} tickLine={false} minTickGap={24} />
            <YAxis allowDecimals={false} domain={domain} tick={{ fill: "var(--text-faint)", fontSize: 11 }} axisLine={false} tickLine={false} />
            <Tooltip cursor={{ stroke: "var(--text-faint)", strokeDasharray: "3 3" }} content={<ChartTooltip valueLabel={valueLabel} />} />
            <Area
              type="linear"
              dataKey="value"
              stroke="var(--series-1)"
              strokeWidth={2}
              fill={`url(#fill-${title.replace(/\W/g, "")})`}
              connectNulls
              dot={false}
              activeDot={{ r: 4, stroke: "var(--surface)", strokeWidth: 2 }}
              isAnimationActive={false}
            />
          </AreaChart>
        </ResponsiveContainer>
      </div>
    </ChartCard>
  );
}
