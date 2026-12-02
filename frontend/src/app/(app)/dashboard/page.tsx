"use client";

import { Activity as ActivityIcon, Bug, FileCode2, FlaskConical, GitBranch, Gauge, MessageSquareCode, ScanSearch } from "lucide-react";
import Link from "next/link";
import { TrendChart } from "@/components/charts/trend-chart";
import { ActivityFeed } from "@/components/history/activity-feed";
import { AnalysisTable } from "@/components/history/analysis-table";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { StatCard } from "@/components/ui/stat-card";
import { EmptyState, ErrorState } from "@/components/ui/states";
import { useAuth } from "@/lib/auth";
import { useResource } from "@/lib/hooks";
import type { Analytics, AnalysisSummary, Page } from "@/lib/types";

const QUICK_ACTIONS = [
  { href: "/review", label: "Review code", icon: FileCode2 },
  { href: "/bugs", label: "Detect bugs", icon: Bug },
  { href: "/explain", label: "Explain code", icon: MessageSquareCode },
  { href: "/tests", label: "Generate tests", icon: FlaskConical },
  { href: "/github", label: "Analyse a repository", icon: GitBranch },
];

export default function DashboardPage() {
  const { user } = useAuth();
  const analytics = useResource<Analytics>("/api/analytics?days=14");
  const recent = useResource<Page<AnalysisSummary>>("/api/analyses?size=5");

  return (
    <>
      <PageHeader title={user ? `Welcome back, ${user.displayName}` : "Dashboard"} description="Your recent analyses and code-quality signals." />

      <div className="mb-6 flex flex-wrap gap-2">
        {QUICK_ACTIONS.map(({ href, label, icon: Icon }) => (
          <Link key={href} href={href} className="flex items-center gap-2 rounded-md border border-border bg-surface px-3 py-2 text-sm text-text hover:bg-surface-2">
            <Icon className="size-4 text-accent" />
            {label}
          </Link>
        ))}
      </div>

      {analytics.loading ? (
        <LoadingState />
      ) : analytics.error ? (
        <ErrorState message={analytics.error} onRetry={analytics.reload} />
      ) : analytics.data ? (
        <div className="space-y-6">
          <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard label="Analyses" value={analytics.data.totalAnalyses} icon={<ScanSearch className="size-4" />} />
            <StatCard label="Issues detected" value={analytics.data.totalFindings} icon={<Bug className="size-4" />} />
            <StatCard
              label="Avg. static quality score"
              value={analytics.data.averageQualityScore ?? "—"}
              hint="Deterministic; see methodology in docs"
              icon={<Gauge className="size-4" />}
            />
            <StatCard label="Repositories tracked" value={analytics.data.repositoriesTracked} icon={<GitBranch className="size-4" />} />
          </div>

          <div className="grid gap-6 lg:grid-cols-3">
            <div className="lg:col-span-2">
              <TrendChart
                title="Analyses per day"
                description="Last 14 days"
                valueLabel="analyses"
                points={analytics.data.trend.map((p) => ({ date: p.date, value: p.analyses }))}
              />
            </div>
            <Card>
              <CardHeader title="Recent activity" action={<ActivityIcon className="size-4 text-faint" />} />
              <CardBody>
                {analytics.data.recentActivity.length ? (
                  <ActivityFeed items={analytics.data.recentActivity.slice(0, 6)} />
                ) : (
                  <EmptyState title="No activity yet" />
                )}
              </CardBody>
            </Card>
          </div>
        </div>
      ) : null}

      <Card className="mt-6">
        <CardHeader
          title="Recent analyses"
          action={
            <Link href="/history" className="text-xs text-accent hover:underline">
              View all
            </Link>
          }
        />
        {recent.loading ? (
          <LoadingState />
        ) : recent.error ? (
          <ErrorState message={recent.error} onRetry={recent.reload} />
        ) : recent.data?.content.length ? (
          <AnalysisTable items={recent.data.content} />
        ) : (
          <EmptyState
            title="No analyses yet"
            description="Submit code for review, bug detection, explanation or test generation to get started."
            action={
              <Link href="/analysis" className="rounded-md bg-accent px-3 py-1.5 text-sm font-medium text-accent-text">
                Analyse code
              </Link>
            }
          />
        )}
      </Card>
    </>
  );
}
