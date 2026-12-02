"use client";

import { cn } from "@/lib/cn";

export function Tabs<T extends string>({ value, onChange, items, label }: { value: T; onChange: (v: T) => void; items: { value: T; label: string; count?: number }[]; label: string }) {
  return (
    <div role="tablist" aria-label={label} className="flex gap-1 border-b border-border">
      {items.map((item) => (
        <button
          key={item.value}
          role="tab"
          aria-selected={value === item.value}
          onClick={() => onChange(item.value)}
          className={cn(
            "-mb-px border-b-2 px-3 py-2 text-xs font-medium transition-colors",
            value === item.value ? "border-accent text-text" : "border-transparent text-muted hover:text-text",
          )}
        >
          {item.label}
          {item.count !== undefined && <span className="ml-1.5 rounded bg-surface-3 px-1.5 py-0.5 text-[10px] text-muted">{item.count}</span>}
        </button>
      ))}
    </div>
  );
}
