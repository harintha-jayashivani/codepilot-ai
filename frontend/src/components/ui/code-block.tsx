import { cn } from "@/lib/cn";
import { CopyButton } from "./copy-button";

export function CodeBlock({ code, title, className }: { code: string; title?: string; className?: string }) {
  return (
    <div className={cn("overflow-hidden rounded-md border border-border bg-code", className)}>
      <div className="flex items-center justify-between border-b border-border px-3 py-1">
        <span className="font-mono text-[11px] text-faint">{title ?? "code"}</span>
        <CopyButton text={code} />
      </div>
      <pre className="scroll-thin max-h-[28rem] overflow-auto p-3 text-xs leading-relaxed text-text">
        <code>{code}</code>
      </pre>
    </div>
  );
}
