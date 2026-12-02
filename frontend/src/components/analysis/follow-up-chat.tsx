"use client";

import { Send } from "lucide-react";
import { useState, type FormEvent } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { Textarea } from "@/components/ui/form";
import { Markdown } from "@/components/ui/markdown";
import { api, errorMessage } from "@/lib/api";
import { cn } from "@/lib/cn";
import type { AnalysisDetail } from "@/lib/types";

export function FollowUpChat({ analysis, onUpdate }: { analysis: AnalysisDetail; onUpdate: (a: AnalysisDetail) => void }) {
  const [question, setQuestion] = useState("");
  const [sending, setSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function ask(e: FormEvent) {
    e.preventDefault();
    const q = question.trim();
    if (!q) return;
    setSending(true);
    setError(null);
    try {
      const updated = await api.post<AnalysisDetail>(`/api/analyses/${analysis.id}/messages`, { question: q });
      onUpdate(updated);
      setQuestion("");
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSending(false);
    }
  }

  return (
    <Card>
      <CardHeader title="Ask a follow-up question" description="Questions keep the code and earlier answers as context." />
      <CardBody className="space-y-4">
        {analysis.messages.length > 0 && (
          <ol className="space-y-3" aria-label="Conversation">
            {analysis.messages.map((m) => (
              <li
                key={m.id}
                className={cn("rounded-lg px-3.5 py-2.5", m.role === "USER" ? "ml-auto max-w-[85%] bg-accent-soft text-sm text-text" : "border border-border bg-surface-2")}
              >
                {m.role === "USER" ? m.content : <Markdown text={m.content} />}
              </li>
            ))}
          </ol>
        )}
        <form onSubmit={ask} className="flex items-end gap-2">
          <Textarea
            aria-label="Follow-up question"
            rows={2}
            maxLength={2000}
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="e.g. Why is a HashMap used on line 14?"
            onKeyDown={(e) => {
              if (e.key === "Enter" && (e.metaKey || e.ctrlKey)) void ask(e);
            }}
          />
          <Button type="submit" loading={sending} aria-label="Send question">
            <Send className="size-4" />
          </Button>
        </form>
        {error && (
          <p role="alert" className="text-sm text-danger">
            {error}
          </p>
        )}
      </CardBody>
    </Card>
  );
}
