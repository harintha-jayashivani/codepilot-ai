"use client";

import { InlineNotice } from "@/components/ui/states";
import { useCapabilities } from "@/lib/hooks";

/** Warns when the backend has no AI provider configured (static analysis still works for review/bugs). */
export function AiAvailabilityNotice({ requiresAi }: { requiresAi: boolean }) {
  const caps = useCapabilities();
  if (!caps || caps.aiAvailable) return null;
  return (
    <InlineNotice tone="warning">
      {requiresAi
        ? "The AI provider is not configured on the server (ANTHROPIC_API_KEY), so this feature is currently unavailable."
        : "The AI provider is not configured on the server. You will receive deterministic static-analysis results only."}
    </InlineNotice>
  );
}
