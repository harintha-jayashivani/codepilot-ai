import type { ReactNode } from "react";
import { cn } from "@/lib/cn";
import type { FindingSource, Severity } from "@/lib/types";

export function Badge({ children, className }: { children: ReactNode; className?: string }) {
  return (
    <span className={cn("inline-flex items-center gap-1 rounded px-1.5 py-0.5 text-[11px] font-medium leading-none", className)}>
      {children}
    </span>
  );
}

const severityStyles: Record<Severity, string> = {
  CRITICAL: "text-critical bg-critical/12 ring-1 ring-critical/30",
  HIGH: "text-high bg-high/12 ring-1 ring-high/30",
  MEDIUM: "text-medium bg-medium/12 ring-1 ring-medium/30",
  LOW: "text-low bg-low/12 ring-1 ring-low/30",
  INFO: "text-info bg-info/12 ring-1 ring-info/30",
};

export function SeverityBadge({ severity }: { severity: Severity }) {
  return <Badge className={severityStyles[severity]}>{severity.charAt(0) + severity.slice(1).toLowerCase()}</Badge>;
}

export function SourceBadge({ source }: { source: FindingSource }) {
  return source === "STATIC" ? (
    <Badge className="bg-success/12 text-success ring-1 ring-success/30">Static · confirmed</Badge>
  ) : (
    <Badge className="bg-accent-soft text-accent ring-1 ring-accent/30">AI · potential</Badge>
  );
}

export function StatusBadge({ status }: { status: "COMPLETED" | "PARTIAL" | "FAILED" }) {
  const styles = {
    COMPLETED: "bg-success/12 text-success",
    PARTIAL: "bg-medium/12 text-medium",
    FAILED: "bg-danger/12 text-danger",
  } as const;
  return <Badge className={styles[status]}>{status.charAt(0) + status.slice(1).toLowerCase()}</Badge>;
}
