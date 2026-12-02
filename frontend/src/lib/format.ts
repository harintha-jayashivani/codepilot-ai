import type { AnalysisType, CodeLanguage, Language, Severity } from "./types";

export const LANGUAGES: { value: CodeLanguage; label: string; monaco: string; extensions: string[] }[] = [
  { value: "JAVA", label: "Java", monaco: "java", extensions: [".java"] },
  { value: "PYTHON", label: "Python", monaco: "python", extensions: [".py"] },
  { value: "JAVASCRIPT", label: "JavaScript", monaco: "javascript", extensions: [".js", ".jsx", ".mjs", ".cjs"] },
  { value: "TYPESCRIPT", label: "TypeScript", monaco: "typescript", extensions: [".ts", ".tsx"] },
];

export const SEVERITIES: Severity[] = ["CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO"];

export const MAX_UPLOAD_BYTES = 200_000;

export function languageLabel(language: Language): string {
  return LANGUAGES.find((l) => l.value === language)?.label ?? (language === "MIXED" ? "Mixed" : language);
}

export function monacoLanguage(language: CodeLanguage): string {
  return LANGUAGES.find((l) => l.value === language)?.monaco ?? "plaintext";
}

export function languageFromFileName(fileName: string): CodeLanguage | null {
  const lower = fileName.toLowerCase();
  const match = LANGUAGES.find((l) => l.extensions.some((ext) => lower.endsWith(ext)));
  return match?.value ?? null;
}

export type FileValidation = { ok: true; language: CodeLanguage } | { ok: false; error: string };

/** Client-side upload validation (the backend validates again). */
export function validateSourceFile(file: { name: string; size: number }): FileValidation {
  const language = languageFromFileName(file.name);
  if (!language) {
    return { ok: false, error: "Unsupported file type. Use .java, .py, .js, .jsx, .ts or .tsx files." };
  }
  if (file.size === 0) {
    return { ok: false, error: "The file is empty." };
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    return { ok: false, error: `File is too large (max ${Math.round(MAX_UPLOAD_BYTES / 1000)} KB).` };
  }
  return { ok: true, language };
}

export const ANALYSIS_TYPE_LABELS: Record<AnalysisType, string> = {
  REVIEW: "Code review",
  BUG_DETECTION: "Bug detection",
  EXPLANATION: "Explanation",
  TEST_GENERATION: "Test generation",
  REPOSITORY: "Repository",
};

export function categoryLabel(category: string): string {
  return category
    .toLowerCase()
    .split("_")
    .map((w) => w.charAt(0).toUpperCase() + w.slice(1))
    .join(" ");
}

export function formatDate(iso: string): string {
  return new Date(iso).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });
}

export function relativeTime(iso: string, now: Date = new Date()): string {
  const seconds = Math.round((now.getTime() - new Date(iso).getTime()) / 1000);
  if (seconds < 60) return "just now";
  const minutes = Math.round(seconds / 60);
  if (minutes < 60) return `${minutes}m ago`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.round(hours / 24);
  if (days < 30) return `${days}d ago`;
  return new Date(iso).toLocaleDateString();
}

export function lineRange(start?: number, end?: number): string | null {
  if (!start) return null;
  return end && end !== start ? `L${start}–${end}` : `L${start}`;
}
