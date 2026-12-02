"use client";

import { useEffect, useState } from "react";
import { AnalysisTable } from "@/components/history/analysis-table";
import { Button } from "@/components/ui/button";
import { Card } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Input, Select } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import { LoadingState } from "@/components/ui/spinner";
import { EmptyState, ErrorState } from "@/components/ui/states";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage, queryString } from "@/lib/api";
import { ANALYSIS_TYPE_LABELS, LANGUAGES } from "@/lib/format";
import { useResource } from "@/lib/hooks";
import type { AnalysisSummary, AnalysisType, Page } from "@/lib/types";

const PAGE_SIZE = 15;

export default function HistoryPage() {
  const toast = useToast();
  const [search, setSearch] = useState("");
  const [query, setQuery] = useState("");
  const [type, setType] = useState("");
  const [language, setLanguage] = useState("");
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [page, setPage] = useState(0);
  const [pendingDelete, setPendingDelete] = useState<AnalysisSummary | null>(null);
  const [deleting, setDeleting] = useState(false);

  // Debounce free-text search
  useEffect(() => {
    const t = setTimeout(() => {
      setQuery(search);
      setPage(0);
    }, 300);
    return () => clearTimeout(t);
  }, [search]);

  const path = `/api/analyses${queryString({ q: query, type, language, from, to, page, size: PAGE_SIZE })}`;
  const { data, error, loading, reload } = useResource<Page<AnalysisSummary>>(path);
  const filtered = Boolean(query || type || language || from || to);

  async function confirmDelete() {
    if (!pendingDelete) return;
    setDeleting(true);
    try {
      await api.delete(`/api/analyses/${pendingDelete.id}`);
      toast.success(`Deleted "${pendingDelete.title}"`);
      setPendingDelete(null);
      if (data && data.content.length === 1 && page > 0) setPage(page - 1);
      else reload();
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setDeleting(false);
    }
  }

  return (
    <>
      <PageHeader title="Analysis History" description="Search, filter and manage your previous analyses." />
      <Card>
        <div className="grid gap-2 border-b border-border p-4 sm:grid-cols-2 lg:grid-cols-[1fr_11rem_10rem_9.5rem_9.5rem_auto]">
          <Input aria-label="Search analyses" placeholder="Search title, file or summary…" value={search} onChange={(e) => setSearch(e.target.value)} />
          <Select aria-label="Filter by analysis type" value={type} onChange={(e) => { setType(e.target.value); setPage(0); }}>
            <option value="">All types</option>
            {(Object.keys(ANALYSIS_TYPE_LABELS) as AnalysisType[]).map((t) => (
              <option key={t} value={t}>
                {ANALYSIS_TYPE_LABELS[t]}
              </option>
            ))}
          </Select>
          <Select aria-label="Filter by language" value={language} onChange={(e) => { setLanguage(e.target.value); setPage(0); }}>
            <option value="">All languages</option>
            {LANGUAGES.map((l) => (
              <option key={l.value} value={l.value}>
                {l.label}
              </option>
            ))}
            <option value="MIXED">Mixed</option>
          </Select>
          <Input type="date" aria-label="From date" value={from} max={to || undefined} onChange={(e) => { setFrom(e.target.value); setPage(0); }} />
          <Input type="date" aria-label="To date" value={to} min={from || undefined} onChange={(e) => { setTo(e.target.value); setPage(0); }} />
          <Button
            variant="ghost"
            disabled={!filtered && !search}
            onClick={() => {
              setSearch("");
              setQuery("");
              setType("");
              setLanguage("");
              setFrom("");
              setTo("");
              setPage(0);
            }}
          >
            Clear
          </Button>
        </div>
        {loading && !data ? (
          <LoadingState />
        ) : error ? (
          <ErrorState message={error} onRetry={reload} />
        ) : data && data.content.length > 0 ? (
          <>
            <AnalysisTable items={data.content} onDelete={setPendingDelete} />
            <div className="flex items-center justify-between border-t border-border px-5 py-3 text-xs text-muted">
              <span>
                {data.totalElements} result{data.totalElements === 1 ? "" : "s"}
              </span>
              <div className="flex items-center gap-2">
                <Button variant="secondary" size="sm" disabled={page === 0} onClick={() => setPage(page - 1)}>
                  Previous
                </Button>
                <span>
                  Page {data.page + 1} of {Math.max(1, data.totalPages)}
                </span>
                <Button variant="secondary" size="sm" disabled={page + 1 >= data.totalPages} onClick={() => setPage(page + 1)}>
                  Next
                </Button>
              </div>
            </div>
          </>
        ) : (
          <EmptyState
            title={filtered ? "No analyses match your filters" : "No analyses yet"}
            description={filtered ? "Try broadening your search." : "Your reviews, bug scans, explanations and generated tests will appear here."}
          />
        )}
      </Card>
      <ConfirmDialog
        open={pendingDelete !== null}
        title="Delete analysis?"
        description={`"${pendingDelete?.title ?? ""}" and its findings, tests and messages will be permanently deleted.`}
        loading={deleting}
        onConfirm={confirmDelete}
        onCancel={() => setPendingDelete(null)}
      />
    </>
  );
}
