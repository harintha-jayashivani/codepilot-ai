import type { ReactNode } from "react";
import { Card } from "./card";

export function StatCard({ label, value, hint, icon }: { label: string; value: ReactNode; hint?: string; icon?: ReactNode }) {
  return (
    <Card className="p-4">
      <div className="flex items-center justify-between text-xs text-muted">
        <span>{label}</span>
        <span className="text-faint">{icon}</span>
      </div>
      <div className="mt-2 text-2xl font-semibold tabular-nums tracking-tight text-text">{value}</div>
      {hint && <p className="mt-1 text-xs text-faint">{hint}</p>}
    </Card>
  );
}
