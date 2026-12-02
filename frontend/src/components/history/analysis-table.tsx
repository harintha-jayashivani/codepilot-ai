"use client";

import { Trash2 } from "lucide-react";
import Link from "next/link";
import { StatusBadge } from "@/components/ui/badge";
import { ScoreBadge } from "@/components/analysis/score-badge";
import { ANALYSIS_TYPE_LABELS, languageLabel, relativeTime } from "@/lib/format";
import type { AnalysisSummary } from "@/lib/types";

export function AnalysisTable({ items, onDelete }: { items: AnalysisSummary[]; onDelete?: (item: AnalysisSummary) => void }) {
  return (
    <div className="overflow-x-auto">
      <table className="w-full text-sm">
        <thead>
          <tr className="border-b border-border text-left text-xs text-muted">
            <th className="px-5 py-2 font-medium">Analysis</th>
            <th className="px-3 py-2 font-medium">Type</th>
            <th className="px-3 py-2 font-medium">Language</th>
            <th className="px-3 py-2 text-right font-medium">Findings</th>
            <th className="px-3 py-2 text-right font-medium">Score</th>
            <th className="px-3 py-2 font-medium">When</th>
            {onDelete && <th className="w-10 px-3 py-2" aria-label="Actions" />}
          </tr>
        </thead>
        <tbody>
          {items.map((a) => (
            <tr key={a.id} className="border-b border-border last:border-0 hover:bg-surface-2/60">
              <td className="max-w-xs px-5 py-2.5">
                <Link href={`/history/${a.id}`} className="block truncate font-medium text-text hover:text-accent">
                  {a.title}
                </Link>
                {a.status !== "COMPLETED" && (
                  <span className="mt-0.5 inline-block">
                    <StatusBadge status={a.status} />
                  </span>
                )}
              </td>
              <td className="px-3 py-2.5 text-xs text-muted">{ANALYSIS_TYPE_LABELS[a.type]}</td>
              <td className="px-3 py-2.5 text-xs text-muted">{languageLabel(a.language)}</td>
              <td className="px-3 py-2.5 text-right tabular-nums text-muted">
                {a.findingCount}
                {(a.severityCounts.CRITICAL ?? 0) + (a.severityCounts.HIGH ?? 0) > 0 && (
                  <span className="ml-1.5 text-[11px] text-high">({(a.severityCounts.CRITICAL ?? 0) + (a.severityCounts.HIGH ?? 0)} high+)</span>
                )}
              </td>
              <td className="px-3 py-2.5 text-right">{a.qualityScore != null ? <ScoreBadge score={a.qualityScore} size="sm" /> : <span className="text-faint">—</span>}</td>
              <td className="whitespace-nowrap px-3 py-2.5 text-xs text-faint" title={a.createdAt}>
                {relativeTime(a.createdAt)}
              </td>
              {onDelete && (
                <td className="px-3 py-2.5">
                  <button onClick={() => onDelete(a)} aria-label={`Delete ${a.title}`} className="rounded p-1 text-faint hover:bg-danger/10 hover:text-danger">
                    <Trash2 className="size-4" />
                  </button>
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
