"use client";

import { ArrowLeft, Trash2 } from "lucide-react";
import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { useState } from "react";
import { AnalysisResult } from "@/components/analysis/analysis-result";
import { Button } from "@/components/ui/button";
import { Card, CardHeader } from "@/components/ui/card";
import { CodeBlock } from "@/components/ui/code-block";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { LoadingState } from "@/components/ui/spinner";
import { ErrorState } from "@/components/ui/states";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage } from "@/lib/api";
import { useResource } from "@/lib/hooks";
import type { AnalysisDetail } from "@/lib/types";

export default function AnalysisDetailPage() {
  const { id } = useParams<{ id: string }>();
  const router = useRouter();
  const toast = useToast();
  const { data, error, loading, reload, setData } = useResource<AnalysisDetail>(/^\d+$/.test(id) ? `/api/analyses/${id}` : null);
  const [confirming, setConfirming] = useState(false);
  const [deleting, setDeleting] = useState(false);

  async function remove() {
    setDeleting(true);
    try {
      await api.delete(`/api/analyses/${id}`);
      toast.success("Analysis deleted");
      router.replace("/history");
    } catch (err) {
      toast.error(errorMessage(err));
      setDeleting(false);
    }
  }

  return (
    <>
      <div className="mb-4 flex items-center justify-between">
        <Link href="/history" className="flex items-center gap-1.5 text-sm text-muted hover:text-text">
          <ArrowLeft className="size-4" /> History
        </Link>
        {data && (
          <Button variant="secondary" size="sm" onClick={() => setConfirming(true)}>
            <Trash2 className="size-3.5" /> Delete
          </Button>
        )}
      </div>
      {loading ? (
        <LoadingState />
      ) : error || !data ? (
        <ErrorState message={error ?? "Analysis not found"} onRetry={error ? reload : undefined} />
      ) : (
        <div className="space-y-4">
          <AnalysisResult analysis={data} onUpdate={setData} />
          {data.sourceCode && (
            <Card>
              <CardHeader title="Submitted code" description="Stored with likely secrets redacted. Disable storage in Settings." />
              <div className="p-4">
                <CodeBlock code={data.sourceCode} title={data.fileName ?? data.language.toLowerCase()} />
              </div>
            </Card>
          )}
        </div>
      )}
      <ConfirmDialog
        open={confirming}
        title="Delete analysis?"
        description="This analysis and all of its findings, tests and messages will be permanently deleted."
        loading={deleting}
        onConfirm={remove}
        onCancel={() => setConfirming(false)}
      />
    </>
  );
}
