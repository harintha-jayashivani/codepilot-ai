"use client";

import { Bug, FileCode2, FlaskConical, MessageSquareCode } from "lucide-react";
import { useState } from "react";
import { Workbench } from "@/components/analysis/workbench";
import { PageHeader } from "@/components/ui/page-header";
import { cn } from "@/lib/cn";

const ACTIONS = [
  { value: "review", label: "Review", endpoint: "/api/analyses/review", icon: FileCode2, requiresAi: false, text: "Quality, maintainability & performance" },
  { value: "bugs", label: "Find bugs", endpoint: "/api/analyses/bugs", icon: Bug, requiresAi: false, text: "Static + AI bug detection" },
  { value: "explain", label: "Explain", endpoint: "/api/analyses/explain", icon: MessageSquareCode, requiresAi: true, text: "Understand unfamiliar code" },
  { value: "tests", label: "Generate tests", endpoint: "/api/analyses/tests", icon: FlaskConical, requiresAi: true, text: "Unit tests with edge cases" },
] as const;

export default function CodeAnalysisPage() {
  const [action, setAction] = useState<(typeof ACTIONS)[number]["value"]>("review");
  const selected = ACTIONS.find((a) => a.value === action)!;
  return (
    <>
      <PageHeader title="Code Analysis" description="Paste or upload code once, then choose what CodePilot should do with it." />
      <div role="radiogroup" aria-label="Analysis type" className="mb-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {ACTIONS.map(({ value, label, icon: Icon, text }) => (
          <button
            key={value}
            role="radio"
            aria-checked={action === value}
            onClick={() => setAction(value)}
            className={cn(
              "rounded-lg border p-4 text-left transition-colors",
              action === value ? "border-accent bg-accent-soft" : "border-border bg-surface hover:bg-surface-2",
            )}
          >
            <Icon className={cn("size-5", action === value ? "text-accent" : "text-faint")} />
            <p className="mt-2 text-sm font-medium text-text">{label}</p>
            <p className="mt-0.5 text-xs text-muted">{text}</p>
          </button>
        ))}
      </div>
      <Workbench endpoint={selected.endpoint} submitLabel={selected.label} requiresAi={selected.requiresAi} />
    </>
  );
}
