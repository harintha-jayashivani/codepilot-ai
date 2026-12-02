"use client";

import { ArrowLeft, ChevronRight, File, Folder, ShieldAlert } from "lucide-react";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useMemo, useState } from "react";
import { AiAvailabilityNotice } from "@/components/analysis/ai-availability";
import { AnalysisResult } from "@/components/analysis/analysis-result";
import { AnalysisTable } from "@/components/history/analysis-table";
import { Button } from "@/components/ui/button";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { Input } from "@/components/ui/form";
import { LoadingState } from "@/components/ui/spinner";
import { EmptyState, ErrorState, InlineNotice } from "@/components/ui/states";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage } from "@/lib/api";
import { cn } from "@/lib/cn";
import { useResource } from "@/lib/hooks";
import type { AnalysisDetail, AnalysisSummary, Page, RepositoryTree } from "@/lib/types";

const MAX_FILES = 15;

export default function RepositoryPage() {
  const { id } = useParams<{ id: string }>();
  const toast = useToast();
  const valid = /^\d+$/.test(id);
  const tree = useResource<RepositoryTree>(valid ? `/api/github/repos/${id}/tree` : null);
  const history = useResource<Page<AnalysisSummary>>(valid ? `/api/analyses?repositoryId=${id}&size=5` : null);
  const [selected, setSelected] = useState<Set<string>>(new Set());
  const [filter, setFilter] = useState("");
  const [onlySupported, setOnlySupported] = useState(true);
  const [analysing, setAnalysing] = useState(false);
  const [result, setResult] = useState<AnalysisDetail | null>(null);

  const entries = useMemo(() => {
    const all = tree.data?.entries ?? [];
    const q = filter.trim().toLowerCase();
    return all.filter((e) => (onlySupported ? e.type === "file" && e.supported : true)).filter((e) => !q || e.path.toLowerCase().includes(q));
  }, [tree.data, filter, onlySupported]);

  function toggle(path: string) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(path)) next.delete(path);
      else if (next.size < MAX_FILES) next.add(path);
      else toast.error(`Select at most ${MAX_FILES} files per analysis`);
      return next;
    });
  }

  async function analyse() {
    setAnalysing(true);
    try {
      const analysis = await api.post<AnalysisDetail>(`/api/github/repos/${id}/analyze`, { paths: [...selected] });
      setResult(analysis);
      history.reload();
      toast.success("Repository analysis complete");
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setAnalysing(false);
    }
  }

  return (
    <>
      <Link href="/github" className="mb-4 flex w-fit items-center gap-1.5 text-sm text-muted hover:text-text">
        <ArrowLeft className="size-4" /> Repositories
      </Link>
      {tree.loading ? (
        <LoadingState label="Loading repository structure…" />
      ) : tree.error || !tree.data ? (
        <ErrorState message={tree.error ?? "Repository not found"} onRetry={tree.error ? tree.reload : undefined} />
      ) : (
        <div className="space-y-6">
          <div>
            <h1 className="font-mono text-xl font-semibold text-text">{tree.data.fullName}</h1>
            <p className="mt-1 text-sm text-muted">
              Branch <span className="font-mono">{tree.data.branch}</span> · {tree.data.entries.filter((e) => e.type === "file").length} files
            </p>
          </div>
          <AiAvailabilityNotice requiresAi={false} />
          {tree.data.hiddenSensitiveCount > 0 && (
            <InlineNotice>
              <span className="flex items-center gap-1.5">
                <ShieldAlert className="size-3.5" />
                {tree.data.hiddenSensitiveCount} file(s) that may contain secrets (e.g. .env, keys, credentials) are hidden and can never be analysed.
              </span>
            </InlineNotice>
          )}
          {tree.data.truncated && <InlineNotice tone="warning">This repository is large; only part of the file tree is shown.</InlineNotice>}

          <Card>
            <CardHeader
              title="Repository structure"
              description={`Select up to ${MAX_FILES} supported source files (Java, Python, JavaScript, TypeScript).`}
              action={
                <Button size="sm" disabled={selected.size === 0} loading={analysing} onClick={analyse}>
                  Analyse {selected.size || ""} file{selected.size === 1 ? "" : "s"}
                </Button>
              }
            />
            <div className="flex flex-wrap items-center gap-3 border-b border-border px-5 py-3">
              <Input aria-label="Filter files" placeholder="Filter by path…" value={filter} onChange={(e) => setFilter(e.target.value)} className="max-w-xs" />
              <label className="flex items-center gap-1.5 text-xs text-muted">
                <input type="checkbox" checked={onlySupported} onChange={(e) => setOnlySupported(e.target.checked)} className="accent-[var(--accent)]" />
                Supported source files only
              </label>
              {selected.size > 0 && (
                <button className="text-xs text-accent hover:underline" onClick={() => setSelected(new Set())}>
                  Clear selection
                </button>
              )}
            </div>
            <CardBody className="scroll-thin max-h-[28rem] overflow-y-auto p-0">
              {entries.length === 0 ? (
                <EmptyState title="No matching files" />
              ) : (
                <ul aria-label="Repository files">
                  {entries.map((e) => {
                    const depth = e.path.split("/").length - 1;
                    const name = onlySupported || filter ? e.path : e.path.split("/").pop();
                    return (
                      <li key={e.path}>
                        {e.type === "dir" ? (
                          <div className="flex items-center gap-2 px-5 py-1 text-xs text-muted" style={{ paddingLeft: 20 + depth * 14 }}>
                            <ChevronRight className="size-3" />
                            <Folder className="size-3.5" />
                            {name}
                          </div>
                        ) : (
                          <label
                            className={cn("flex items-center gap-2 px-5 py-1 text-xs", e.supported ? "cursor-pointer text-text hover:bg-surface-2" : "text-faint")}
                            style={{ paddingLeft: 20 + (onlySupported || filter ? 0 : depth * 14) }}
                          >
                            <input
                              type="checkbox"
                              disabled={!e.supported}
                              checked={selected.has(e.path)}
                              onChange={() => toggle(e.path)}
                              className="accent-[var(--accent)]"
                              aria-label={`Select ${e.path}`}
                            />
                            <File className="size-3.5 text-faint" />
                            <span className="font-mono">{name}</span>
                            <span className="ml-auto text-[10px] text-faint">{(e.size / 1024).toFixed(1)} KB</span>
                          </label>
                        )}
                      </li>
                    );
                  })}
                </ul>
              )}
            </CardBody>
          </Card>

          {analysing && (
            <p role="status" className="text-center text-sm text-muted">
              Fetching files and analysing… this can take a minute.
            </p>
          )}
          {result && <AnalysisResult analysis={result} />}

          <Card>
            <CardHeader title="Analysis history for this repository" />
            {history.data?.content.length ? <AnalysisTable items={history.data.content} /> : <EmptyState title="Not analysed yet" />}
          </Card>
        </div>
      )}
    </>
  );
}
