"use client";

import { ChevronDown } from "lucide-react";
import { useMemo, useState } from "react";
import { SeverityBadge, SourceBadge } from "@/components/ui/badge";
import { CodeBlock } from "@/components/ui/code-block";
import { EmptyState } from "@/components/ui/states";
import { Tabs } from "@/components/ui/tabs";
import { cn } from "@/lib/cn";
import { SEVERITIES, categoryLabel, lineRange } from "@/lib/format";
import type { Finding, FindingSource, Severity } from "@/lib/types";

type SourceFilter = "ALL" | FindingSource;

export function FindingsList({ findings }: { findings: Finding[] }) {
  const [source, setSource] = useState<SourceFilter>("ALL");
  const [severity, setSeverity] = useState<Severity | "ALL">("ALL");

  const counts = useMemo(
    () => ({
      ALL: findings.length,
      STATIC: findings.filter((f) => f.source === "STATIC").length,
      AI: findings.filter((f) => f.source === "AI").length,
    }),
    [findings],
  );

  const visible = findings
    .filter((f) => source === "ALL" || f.source === source)
    .filter((f) => severity === "ALL" || f.severity === severity)
    .sort((a, b) => SEVERITIES.indexOf(a.severity) - SEVERITIES.indexOf(b.severity) || (a.lineStart ?? 1e9) - (b.lineStart ?? 1e9));

  return (
    <div>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <Tabs
          label="Finding source"
          value={source}
          onChange={setSource}
          items={[
            { value: "ALL", label: "All findings", count: counts.ALL },
            { value: "STATIC", label: "Confirmed (static)", count: counts.STATIC },
            { value: "AI", label: "Potential (AI)", count: counts.AI },
          ]}
        />
        <div className="flex flex-wrap gap-1" role="group" aria-label="Filter by severity">
          {(["ALL", ...SEVERITIES] as const).map((s) => (
            <button
              key={s}
              onClick={() => setSeverity(s)}
              aria-pressed={severity === s}
              className={cn(
                "rounded px-2 py-1 text-[11px] font-medium",
                severity === s ? "bg-surface-3 text-text" : "text-muted hover:text-text",
              )}
            >
              {s === "ALL" ? "Any severity" : s.charAt(0) + s.slice(1).toLowerCase()}
            </button>
          ))}
        </div>
      </div>
      {source === "AI" && counts.AI > 0 && (
        <p className="mt-3 text-xs text-faint">AI findings are model-generated potential issues. Verify them before acting.</p>
      )}
      <ul className="mt-4 space-y-2" aria-label="Findings">
        {visible.length === 0 ? (
          <li>
            <EmptyState title="No findings match" description="Try a different filter." />
          </li>
        ) : (
          visible.map((f) => <FindingItem key={f.id} finding={f} />)
        )}
      </ul>
    </div>
  );
}

function FindingItem({ finding }: { finding: Finding }) {
  const [open, setOpen] = useState(false);
  const location = [finding.fileName, lineRange(finding.lineStart, finding.lineEnd)].filter(Boolean).join(" · ");
  return (
    <li className="rounded-md border border-border bg-surface-2/50">
      <button onClick={() => setOpen(!open)} aria-expanded={open} className="flex w-full items-start gap-3 px-4 py-3 text-left">
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-1.5">
            <SeverityBadge severity={finding.severity} />
            <SourceBadge source={finding.source} />
            <span className="text-[11px] text-faint">{categoryLabel(finding.category)}</span>
            {finding.ruleId && <span className="font-mono text-[11px] text-faint">{finding.ruleId}</span>}
          </div>
          <p className="mt-1.5 text-sm font-medium text-text">{finding.title}</p>
          <p className="mt-0.5 text-sm text-muted">{finding.description}</p>
        </div>
        <div className="flex shrink-0 items-center gap-2">
          {location && <span className="font-mono text-[11px] text-faint">{location}</span>}
          <ChevronDown className={cn("size-4 text-faint transition-transform", open && "rotate-180")} />
        </div>
      </button>
      {open && (
        <div className="space-y-3 border-t border-border px-4 py-3 text-sm">
          {finding.explanation && (
            <div>
              <p className="text-xs font-medium text-muted">Explanation</p>
              <p className="mt-1 text-text">{finding.explanation}</p>
            </div>
          )}
          {finding.recommendation && (
            <div>
              <p className="text-xs font-medium text-muted">Recommended solution</p>
              <p className="mt-1 text-text">{finding.recommendation}</p>
            </div>
          )}
          {finding.suggestedCode && <CodeBlock title="Suggested code" code={finding.suggestedCode} />}
          {!finding.explanation && !finding.recommendation && !finding.suggestedCode && <p className="text-xs text-faint">No further details.</p>}
        </div>
      )}
    </li>
  );
}
