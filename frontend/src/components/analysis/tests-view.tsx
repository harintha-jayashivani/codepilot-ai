"use client";

import { useState } from "react";
import { Badge } from "@/components/ui/badge";
import { Card, CardBody, CardHeader } from "@/components/ui/card";
import { CodeBlock } from "@/components/ui/code-block";
import { CopyButton } from "@/components/ui/copy-button";
import { Tabs } from "@/components/ui/tabs";
import type { GeneratedTest } from "@/lib/types";

const TYPE_LABEL: Record<GeneratedTest["type"], string> = {
  NORMAL: "Normal",
  EDGE_CASE: "Edge case",
  BOUNDARY: "Boundary",
  INVALID_INPUT: "Invalid input",
  EXCEPTION: "Exception",
};

export function TestsView({ tests, setupNotes, completeTestFile }: { tests: GeneratedTest[]; setupNotes?: string; completeTestFile?: string }) {
  const [view, setView] = useState<"cases" | "file">("cases");
  return (
    <Card>
      <CardHeader
        title="Generated tests"
        description="Review before use. Generated tests are never executed by CodePilot."
        action={completeTestFile ? <CopyButton text={completeTestFile} label="Copy test file" /> : undefined}
      />
      <CardBody className="space-y-4">
        {setupNotes && <p className="rounded-md bg-surface-2 px-3 py-2 text-xs text-muted">{setupNotes}</p>}
        <Tabs
          label="Test view"
          value={view}
          onChange={setView}
          items={[
            { value: "cases", label: "Test cases", count: tests.length },
            { value: "file", label: "Complete file" },
          ]}
        />
        {view === "cases" ? (
          <ul className="space-y-3">
            {tests.map((t) => (
              <li key={t.id} className="rounded-md border border-border p-3">
                <div className="flex flex-wrap items-center gap-2">
                  <Badge className="bg-surface-3 text-muted">{TYPE_LABEL[t.type]}</Badge>
                  <span className="font-mono text-xs text-text">{t.name}</span>
                </div>
                <p className="mt-1.5 text-sm text-muted">{t.description}</p>
                <CodeBlock code={t.code} title={t.framework} className="mt-2" />
                {t.explanation && <p className="mt-2 text-xs text-faint">{t.explanation}</p>}
              </li>
            ))}
          </ul>
        ) : completeTestFile ? (
          <CodeBlock code={completeTestFile} title="Complete test file" />
        ) : (
          <p className="text-sm text-muted">No complete file was produced.</p>
        )}
      </CardBody>
    </Card>
  );
}
