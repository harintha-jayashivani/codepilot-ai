"use client";

import { AlertTriangle, Clock, Cpu } from "lucide-react";
import Link from "next/link";
import { StatusBadge } from "@/components/ui/badge";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { ANALYSIS_TYPE_LABELS, formatDate, languageLabel } from "@/lib/format";
import { useCapabilities } from "@/lib/hooks";
import type { AnalysisDetail, ExplanationResult, GeneratedTest } from "@/lib/types";
import { ExplanationView } from "./explanation-view";
import { FindingsList } from "./findings-list";
import { FollowUpChat } from "./follow-up-chat";
import { ScoreBadge } from "./score-badge";
import { TestsView } from "./tests-view";

function asStrings(value: unknown): string[] {
  return Array.isArray(value) ? value.filter((v): v is string => typeof v === "string") : [];
}

function str(value: unknown): string | undefined {
  return typeof value === "string" && value ? value : undefined;
}

export function AnalysisResult({ analysis, onUpdate }: { analysis: AnalysisDetail; onUpdate?: (a: AnalysisDetail) => void }) {
  const caps = useCapabilities();
  const result = analysis.result ?? {};
  const hasFindings = analysis.type === "REVIEW" || analysis.type === "BUG_DETECTION" || analysis.type === "REPOSITORY";

  return (
    <div className="space-y-4" data-testid="analysis-result">
      <Card>
        <CardBody className="flex flex-wrap items-start justify-between gap-4">
          <div className="min-w-0 flex-1">
            <div className="flex flex-wrap items-center gap-2 text-xs text-muted">
              <span>{ANALYSIS_TYPE_LABELS[analysis.type]}</span>
              <span>·</span>
              <span>{languageLabel(analysis.language)}</span>
              <span>·</span>
              <span>{analysis.lineCount} lines</span>
              <StatusBadge status={analysis.status} />
            </div>
            <h2 className="mt-1.5 truncate text-lg font-semibold text-text">{analysis.title}</h2>
            {analysis.summary && <p className="mt-2 max-w-3xl text-sm leading-relaxed text-text">{analysis.summary}</p>}
            <div className="mt-3 flex flex-wrap items-center gap-4 text-[11px] text-faint">
              <span className="flex items-center gap-1">
                <Clock className="size-3" />
                {formatDate(analysis.createdAt)}
                {analysis.durationMs != null && ` · ${(analysis.durationMs / 1000).toFixed(1)}s`}
              </span>
              {analysis.aiModel && (
                <span className="flex items-center gap-1">
                  <Cpu className="size-3" />
                  {analysis.aiModel} · {analysis.inputTokens?.toLocaleString()} in / {analysis.outputTokens?.toLocaleString()} out tokens
                </span>
              )}
              {analysis.repositoryId && (
                <Link href={`/github/${analysis.repositoryId}`} className="text-accent hover:underline">
                  View repository
                </Link>
              )}
            </div>
          </div>
          {analysis.qualityScore != null && (
            <div className="text-right">
              <p className="text-[11px] text-muted">Static quality score</p>
              <ScoreBadge score={analysis.qualityScore} />
            </div>
          )}
        </CardBody>
        {analysis.status === "PARTIAL" && analysis.errorMessage && (
          <div role="status" className="flex items-start gap-2 border-t border-border bg-medium/10 px-5 py-2.5 text-xs text-medium">
            <AlertTriangle className="mt-0.5 size-3.5 shrink-0" />
            <span>
              AI analysis did not complete ({analysis.errorMessage}). Deterministic static-analysis results are shown below.
            </span>
          </div>
        )}
      </Card>

      {(analysis.type === "REVIEW" || analysis.type === "REPOSITORY") && asStrings(result.strengths).length > 0 && (
        <Card>
          <CardHeader title="Strengths" />
          <CardBody>
            <ul className="list-disc space-y-1 pl-5 text-sm text-text">
              {asStrings(result.strengths).map((s) => (
                <li key={s}>{s}</li>
              ))}
            </ul>
          </CardBody>
        </Card>
      )}

      {analysis.type === "REPOSITORY" && <RepositoryDetails result={result} />}

      {hasFindings && (
        <Card>
          <CardHeader
            title="Findings"
            description={
              asStrings(result.staticTools).length
                ? `Static analysers: ${asStrings(result.staticTools).join(", ")}`
                : undefined
            }
          />
          <CardBody>
            <FindingsList findings={analysis.findings} />
          </CardBody>
        </Card>
      )}

      {analysis.type === "EXPLANATION" && analysis.result && <ExplanationView result={analysis.result as unknown as ExplanationResult} />}

      {analysis.type === "TEST_GENERATION" && (
        <TestsView tests={analysis.tests as GeneratedTest[]} setupNotes={str(result.setupNotes)} completeTestFile={str(result.completeTestFile)} />
      )}

      {analysis.followUpAvailable && onUpdate && caps?.aiAvailable && <FollowUpChat analysis={analysis} onUpdate={onUpdate} />}
    </div>
  );
}

function RepositoryDetails({ result }: { result: Record<string, unknown> }) {
  const files = Array.isArray(result.files) ? (result.files as { path: string; language: string; lines: number; staticFindings: number }[]) : [];
  const omitted = asStrings(result.filesOmittedFromAi);
  return (
    <div className="grid gap-4 lg:grid-cols-2">
      {str(result.architecture) && (
        <Card>
          <CardHeader title="Architecture" />
          <CardBody>
            <p className="whitespace-pre-line text-sm text-text">{str(result.architecture)}</p>
            {asStrings(result.technologies).length > 0 && (
              <div className="mt-3 flex flex-wrap gap-1.5">
                {asStrings(result.technologies).map((t) => (
                  <span key={t} className="rounded bg-surface-3 px-2 py-0.5 text-xs text-muted">
                    {t}
                  </span>
                ))}
              </div>
            )}
          </CardBody>
        </Card>
      )}
      {asStrings(result.risks).length > 0 && (
        <Card>
          <CardHeader title="Risks" />
          <CardBody>
            <ul className="list-disc space-y-1 pl-5 text-sm text-text">
              {asStrings(result.risks).map((r) => (
                <li key={r}>{r}</li>
              ))}
            </ul>
          </CardBody>
        </Card>
      )}
      <Card className="lg:col-span-2">
        <CardHeader title="Analysed files" description={omitted.length ? `${omitted.length} file(s) exceeded the AI input budget and received static analysis only.` : undefined} />
        <CardBody className="p-0">
          <table className="w-full text-sm">
            <thead className="text-left text-xs text-muted">
              <tr className="border-b border-border">
                <th className="px-5 py-2 font-medium">File</th>
                <th className="px-5 py-2 font-medium">Language</th>
                <th className="px-5 py-2 text-right font-medium">Lines</th>
                <th className="px-5 py-2 text-right font-medium">Static findings</th>
              </tr>
            </thead>
            <tbody>
              {files.map((f) => (
                <tr key={f.path} className="border-b border-border last:border-0">
                  <td className="px-5 py-2 font-mono text-xs text-text">{f.path}</td>
                  <td className="px-5 py-2 text-xs text-muted">{languageLabel(f.language as never)}</td>
                  <td className="px-5 py-2 text-right tabular-nums text-muted">{f.lines}</td>
                  <td className="px-5 py-2 text-right tabular-nums text-muted">{f.staticFindings}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </CardBody>
      </Card>
    </div>
  );
}
