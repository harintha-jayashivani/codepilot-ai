"use client";

import { useState } from "react";
import { Workbench } from "@/components/analysis/workbench";
import { Field, Select } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";
import type { CodeLanguage, TestFramework } from "@/lib/types";

const FRAMEWORKS: Record<CodeLanguage, { value: TestFramework; label: string }[]> = {
  JAVA: [{ value: "JUNIT5", label: "JUnit 5 + Mockito" }],
  PYTHON: [{ value: "PYTEST", label: "pytest" }],
  JAVASCRIPT: [
    { value: "VITEST", label: "Vitest" },
    { value: "JEST", label: "Jest" },
  ],
  TYPESCRIPT: [
    { value: "VITEST", label: "Vitest" },
    { value: "JEST", label: "Jest" },
  ],
};

export default function TestsPage() {
  const [jsFramework, setJsFramework] = useState<TestFramework>("VITEST");
  return (
    <>
      <PageHeader
        title="Test Generation"
        description="Normal, edge-case, boundary, invalid-input and exception tests. Tests are generated for you to review — never executed."
      />
      <Workbench
        endpoint="/api/analyses/tests"
        submitLabel="Generate tests"
        requiresAi
        buildBody={(input) => ({
          ...input,
          framework: input.language === "JAVASCRIPT" || input.language === "TYPESCRIPT" ? jsFramework : FRAMEWORKS[input.language][0].value,
        })}
        options={(language) => (
          <div className="max-w-xs">
            <Field label="Test framework">
              {(p) =>
                language === "JAVASCRIPT" || language === "TYPESCRIPT" ? (
                  <Select {...p} value={jsFramework} onChange={(e) => setJsFramework(e.target.value as TestFramework)}>
                    {FRAMEWORKS[language].map((f) => (
                      <option key={f.value} value={f.value}>
                        {f.label}
                      </option>
                    ))}
                  </Select>
                ) : (
                  <Select {...p} value={FRAMEWORKS[language][0].value} disabled>
                    <option>{FRAMEWORKS[language][0].label}</option>
                  </Select>
                )
              }
            </Field>
          </div>
        )}
      />
    </>
  );
}
