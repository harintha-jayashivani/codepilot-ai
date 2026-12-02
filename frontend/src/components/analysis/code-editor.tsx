"use client";

import dynamic from "next/dynamic";
import { useState, useSyncExternalStore } from "react";
import { Spinner } from "@/components/ui/spinner";
import { Textarea } from "@/components/ui/form";
import { monacoLanguage } from "@/lib/format";
import type { CodeLanguage } from "@/lib/types";

const Monaco = dynamic(() => import("@monaco-editor/react").then((m) => m.default), {
  ssr: false,
  loading: () => (
    <div className="flex h-full items-center justify-center gap-2 text-xs text-muted">
      <Spinner /> Loading editor…
    </div>
  ),
});

export interface CodeEditorProps {
  value: string;
  onChange: (value: string) => void;
  language: CodeLanguage;
  height?: number;
  readOnly?: boolean;
}

/**
 * Monaco editor with a plain-text fallback. The fallback is better for screen readers and works
 * when the Monaco assets cannot be loaded.
 */
export function CodeEditor({ value, onChange, language, height = 420, readOnly = false }: CodeEditorProps) {
  const [plain, setPlain] = useState(false);
  const dark = useSyncExternalStore(
    (callback) => {
      const observer = new MutationObserver(callback);
      observer.observe(document.documentElement, { attributes: true, attributeFilter: ["class"] });
      return () => observer.disconnect();
    },
    () => document.documentElement.classList.contains("dark"),
    () => true,
  );

  const lines = value.split("\n").length;
  return (
    <div className="overflow-hidden rounded-md border border-border bg-code">
      <div className="flex items-center justify-between border-b border-border px-3 py-1.5 text-[11px] text-faint">
        <span className="font-mono">
          {lines} line{lines === 1 ? "" : "s"}
        </span>
        <label className="flex cursor-pointer items-center gap-1.5">
          <input type="checkbox" checked={plain} onChange={(e) => setPlain(e.target.checked)} className="accent-[var(--accent)]" />
          Plain text editor
        </label>
      </div>
      <div style={{ height }}>
        {plain ? (
          <Textarea
            aria-label="Source code"
            value={value}
            onChange={(e) => onChange(e.target.value)}
            readOnly={readOnly}
            spellCheck={false}
            className="h-full resize-none rounded-none border-0 bg-code font-mono text-xs leading-relaxed"
            placeholder="Paste your code here…"
          />
        ) : (
          <Monaco
            value={value}
            onChange={(v) => onChange(v ?? "")}
            language={monacoLanguage(language)}
            theme={dark ? "vs-dark" : "light"}
            options={{
              readOnly,
              minimap: { enabled: false },
              fontSize: 13,
              scrollBeyondLastLine: false,
              automaticLayout: true,
              tabSize: 4,
              renderLineHighlight: "line",
              padding: { top: 10 },
              ariaLabel: "Source code editor",
            }}
          />
        )}
      </div>
    </div>
  );
}
