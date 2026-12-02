"use client";

import { useState, type ReactNode } from "react";
import { useToast } from "@/components/ui/toast";
import { api, errorMessage } from "@/lib/api";
import type { AnalysisDetail, CodeLanguage } from "@/lib/types";
import { AiAvailabilityNotice } from "./ai-availability";
import { AnalysisResult } from "./analysis-result";
import { CodeInputPanel, type CodeInput } from "./code-input-panel";

export interface WorkbenchProps {
  endpoint: string;
  submitLabel: string;
  requiresAi: boolean;
  buildBody?: (input: CodeInput) => Record<string, unknown>;
  options?: (language: CodeLanguage) => ReactNode;
}

/** Shared "submit code → show analysis" flow used by the feature pages. */
export function Workbench({ endpoint, submitLabel, requiresAi, buildBody, options }: WorkbenchProps) {
  const toast = useToast();
  const [submitting, setSubmitting] = useState(false);
  const [result, setResult] = useState<AnalysisDetail | null>(null);
  const [language, setLanguage] = useState<CodeLanguage>("JAVA");

  async function submit(input: CodeInput) {
    setSubmitting(true);
    try {
      const body = buildBody ? buildBody(input) : { ...input };
      const analysis = await api.post<AnalysisDetail>(endpoint, body);
      setResult(analysis);
      if (analysis.status === "PARTIAL") toast.error("AI analysis was unavailable; showing static results.");
      else toast.success("Analysis complete");
      requestAnimationFrame(() => document.getElementById("result")?.scrollIntoView({ behavior: "smooth", block: "start" }));
    } catch (err) {
      toast.error(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="space-y-6">
      <AiAvailabilityNotice requiresAi={requiresAi} />
      <CodeInputPanel submitLabel={submitLabel} submitting={submitting} onSubmit={submit} onLanguageChange={setLanguage} options={options?.(language)} />
      {submitting && (
        <p role="status" className="text-center text-sm text-muted">
          Analysing… AI analysis can take up to a minute for larger files.
        </p>
      )}
      <div id="result" className="scroll-mt-20">
        {result && <AnalysisResult analysis={result} onUpdate={setResult} />}
      </div>
    </div>
  );
}
