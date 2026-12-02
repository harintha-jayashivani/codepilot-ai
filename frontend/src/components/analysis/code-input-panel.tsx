"use client";

import { Upload } from "lucide-react";
import { useRef, useState, type FormEvent, type ReactNode } from "react";
import { Button } from "@/components/ui/button";
import { Card, CardBody } from "@/components/ui/card";
import { Field, Input, Select } from "@/components/ui/form";
import { LANGUAGES, validateSourceFile } from "@/lib/format";
import type { CodeLanguage } from "@/lib/types";
import { CodeEditor } from "./code-editor";

export interface CodeInput {
  language: CodeLanguage;
  code: string;
  fileName?: string;
  title?: string;
}

export interface CodeInputPanelProps {
  submitLabel: string;
  submitting: boolean;
  onSubmit: (input: CodeInput) => void;
  options?: ReactNode;
  initialLanguage?: CodeLanguage;
  maxChars?: number;
  onLanguageChange?: (language: CodeLanguage) => void;
}

export function CodeInputPanel({ submitLabel, submitting, onSubmit, options, initialLanguage = "JAVA", maxChars = 60000, onLanguageChange }: CodeInputPanelProps) {
  const [language, setLanguage] = useState<CodeLanguage>(initialLanguage);
  const [code, setCode] = useState("");
  const [fileName, setFileName] = useState<string | undefined>();
  const [title, setTitle] = useState("");
  const [error, setError] = useState<string | null>(null);
  const fileInput = useRef<HTMLInputElement>(null);

  function changeLanguage(next: CodeLanguage) {
    setLanguage(next);
    onLanguageChange?.(next);
    if (fileName) setFileName(undefined);
  }

  async function onFile(file: File | undefined) {
    if (!file) return;
    const check = validateSourceFile(file);
    if (!check.ok) {
      setError(check.error);
      return;
    }
    const text = await file.text();
    if (text.includes("\u0000")) {
      setError("Binary files are not supported.");
      return;
    }
    setError(null);
    setCode(text);
    setFileName(file.name);
    setLanguage(check.language);
    onLanguageChange?.(check.language);
  }

  function submit(e: FormEvent) {
    e.preventDefault();
    if (!code.trim()) {
      setError("Paste some code or upload a file first.");
      return;
    }
    if (code.length > maxChars) {
      setError(`Code is too long (${code.length.toLocaleString()} characters, max ${maxChars.toLocaleString()}).`);
      return;
    }
    setError(null);
    onSubmit({ language, code, fileName, title: title.trim() || undefined });
  }

  return (
    <Card>
      <CardBody>
        <form onSubmit={submit} className="space-y-4" aria-label="Code submission">
          <div className="grid gap-3 sm:grid-cols-[10rem_1fr_auto]">
            <Field label="Language">
              {(p) => (
                <Select {...p} value={language} onChange={(e) => changeLanguage(e.target.value as CodeLanguage)}>
                  {LANGUAGES.map((l) => (
                    <option key={l.value} value={l.value}>
                      {l.label}
                    </option>
                  ))}
                </Select>
              )}
            </Field>
            <Field label="Title (optional)">
              {(p) => <Input {...p} value={title} maxLength={255} placeholder={fileName ?? "e.g. Payment service refactor"} onChange={(e) => setTitle(e.target.value)} />}
            </Field>
            <div className="flex items-end">
              <input
                ref={fileInput}
                type="file"
                accept=".java,.py,.js,.jsx,.mjs,.cjs,.ts,.tsx"
                className="sr-only"
                aria-label="Upload source file"
                data-testid="file-input"
                onChange={(e) => {
                  void onFile(e.target.files?.[0]);
                  e.target.value = "";
                }}
              />
              <Button type="button" variant="secondary" onClick={() => fileInput.current?.click()}>
                <Upload className="size-4" />
                Upload file
              </Button>
            </div>
          </div>
          {fileName && (
            <p className="text-xs text-muted">
              Loaded <span className="font-mono text-text">{fileName}</span>
            </p>
          )}
          <CodeEditor value={code} onChange={setCode} language={language} />
          {options}
          {error && (
            <p role="alert" className="text-sm text-danger">
              {error}
            </p>
          )}
          <div className="flex items-center justify-between gap-3">
            <p className="text-xs text-faint">
              Code is analysed, never executed. Likely secrets are redacted before AI processing and storage.
            </p>
            <Button type="submit" loading={submitting}>
              {submitLabel}
            </Button>
          </div>
        </form>
      </CardBody>
    </Card>
  );
}
