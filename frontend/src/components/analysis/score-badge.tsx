import { cn } from "@/lib/cn";

export function scoreTone(score: number): string {
  if (score >= 85) return "text-success";
  if (score >= 60) return "text-medium";
  return "text-danger";
}

/** Displays the deterministic static quality score (see docs/quality-score.md). */
export function ScoreBadge({ score, size = "md" }: { score: number; size?: "sm" | "md" }) {
  return (
    <span
      title="Static quality score: 100 − weighted static findings, normalised per 100 lines"
      className={cn("font-semibold tabular-nums", scoreTone(score), size === "md" ? "text-2xl" : "text-sm")}
    >
      {score}
      <span className={cn("font-normal text-faint", size === "md" ? "text-sm" : "text-[10px]")}>/100</span>
    </span>
  );
}
