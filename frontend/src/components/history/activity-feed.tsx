import Link from "next/link";
import { relativeTime } from "@/lib/format";
import type { Activity } from "@/lib/types";

const EVENT_LABEL: Record<Activity["eventType"], string> = {
  CREATED: "Analysis",
  FOLLOW_UP: "Follow-up",
  DELETED: "Deleted",
  REPO_ANALYZED: "Repository",
};

export function ActivityFeed({ items }: { items: Activity[] }) {
  return (
    <ol className="space-y-3">
      {items.map((a) => (
        <li key={a.id} className="flex items-start gap-3 text-sm">
          <span className="mt-1.5 size-1.5 shrink-0 rounded-full bg-accent" aria-hidden="true" />
          <div className="min-w-0 flex-1">
            {a.analysisId ? (
              <Link href={`/history/${a.analysisId}`} className="text-text hover:text-accent">
                {a.description}
              </Link>
            ) : (
              <span className="text-muted">{a.description}</span>
            )}
            <p className="text-[11px] text-faint">
              {EVENT_LABEL[a.eventType]} · {relativeTime(a.createdAt)}
            </p>
          </div>
        </li>
      ))}
    </ol>
  );
}
