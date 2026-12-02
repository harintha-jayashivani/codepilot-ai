"use client";

import { useState } from "react";
import Link from "next/link";
import { BarListChart } from "@/components/charts/bar-list-chart";
import { TrendChart } from "@/components/charts/trend-chart";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { Select } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { StatCard } from "@/components/ui/stat-card";
import { EmptyState, ErrorState } from "@/components/ui/states";
import { ANALYSIS_TYPE_LABELS, SEVERITIES, categoryLabel, languageLabel, relativeTime } from "@/lib/format";
import { useResource } from "@/lib/hooks";
import type { Analytics, AnalysisType, Language } from "@/lib/types";

export default function AnalyticsPage() {
  const [days, setDays] = useState(30);
  const { data, error, loading, reload } = useResource<Analytics>(`/api/analytics?days=${days}`);

  return (
    <>
      <PageHeader
        title="Analytics"
        description="All figures are computed from your stored analyses."
        actions={
          <Select aria-label="Time range" value={days} onChange={(e) => setDays(Number(e.target.value))} className="w-36">
            <option value={7}>Last 7 days</option>
            <option value={30}>Last 30 days</option>
            <option value={90}>Last 90 days</option>
            <option value={365}>Last 12 months</option>
          </Select>
        }
      />
      {loading && !data ? (
        <LoadingState />
      ) : error ? (
        <ErrorState message={error} onRetry={reload} />
      ) : data ? (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
            <StatCard label="Total analyses" value={data.totalAnalyses} />
            <StatCard label="Issues detected" value={data.totalFindings} />
            <StatCard label="Confirmed (static)" value={data.findingsBySource.STATIC} hint="Deterministic rules & tools" />
            <StatCard label="Potential (AI)" value={data.findingsBySource.AI} hint="Model-generated" />
            <StatCard label="Avg. quality score" value={data.averageQualityScore ?? "—"} hint="Static score, 0–100" />
          </div>

          <div className="grid gap-6 lg:grid-cols-2">
            <TrendChart title="Analyses per day" valueLabel="analyses" points={data.trend.map((p) => ({ date: p.date, value: p.analyses }))} />
            <TrendChart title="Issues found per day" valueLabel="issues" points={data.trend.map((p) => ({ date: p.date, value: p.findings }))} />
            <TrendChart
              title="Average static quality score"
              description="Days without scored analyses are skipped"
              valueLabel="score"
              domain={[0, 100]}
              points={data.trend.map((p) => ({ date: p.date, value: p.averageScore ?? null }))}
            />
            <BarListChart title="Issues by severity" valueLabel="issues" rows={SEVERITIES.map((s) => ({ label: categoryLabel(s), value: data.findingsBySeverity[s] ?? 0 }))} />
            <BarListChart
              title="Issues by category"
              valueLabel="issues"
              rows={Object.entries(data.findingsByCategory)
                .filter(([, v]) => v > 0)
                .sort((a, b) => b[1] - a[1])
                .map(([k, v]) => ({ label: categoryLabel(k), value: v }))}
            />
            <BarListChart
              title="Language distribution"
              valueLabel="analyses"
              rows={(Object.entries(data.analysesByLanguage) as [Language, number][]).map(([k, v]) => ({ label: languageLabel(k), value: v }))}
            />
            <BarListChart
              title="Analyses by type"
              valueLabel="analyses"
              rows={(Object.entries(data.analysesByType) as [AnalysisType, number][]).map(([k, v]) => ({ label: ANALYSIS_TYPE_LABELS[k], value: v }))}
            />
          </div>

          <Card>
            <CardHeader title="Repository analysis" description={`${data.repositoriesTracked} tracked · ${data.repositoryAnalyses} repository analyses`} />
            <CardBody className="p-0">
              {data.topRepositories.length ? (
                <table className="w-full text-sm">
                  <thead>
                    <tr className="border-b border-border text-left text-xs text-muted">
                      <th className="px-5 py-2 font-medium">Repository</th>
                      <th className="px-5 py-2 text-right font-medium">Analyses</th>
                      <th className="px-5 py-2 font-medium">Last analysed</th>
                    </tr>
                  </thead>
                  <tbody>
                    {data.topRepositories.map((r) => (
                      <tr key={r.repositoryId} className="border-b border-border last:border-0">
                        <td className="px-5 py-2">
                          <Link href={`/github/${r.repositoryId}`} className="font-mono text-xs text-text hover:text-accent">
                            {r.fullName}
                          </Link>
                        </td>
                        <td className="px-5 py-2 text-right tabular-nums text-muted">{r.analyses}</td>
                        <td className="px-5 py-2 text-xs text-faint">{relativeTime(r.lastAnalyzedAt)}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              ) : (
                <EmptyState title="No repository analyses yet" />
              )}
            </CardBody>
          </Card>
        </div>
      ) : null}
    </>
  );
}
