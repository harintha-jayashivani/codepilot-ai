"use client";

import { useState } from "react";
import { Workbench } from "@/components/analysis/workbench";
import { Field, Select } from "@/components/ui/form";
import { PageHeader } from "@/components/ui/page-header";

type Depth = "BEGINNER" | "INTERMEDIATE" | "EXPERT";

export default function ExplainPage() {
  const [depth, setDepth] = useState<Depth>("INTERMEDIATE");
  return (
    <>
      <PageHeader title="Code Explanation" description="Overview, line-by-line, functions, algorithm, execution flow and dependencies. Ask follow-up questions afterwards." />
      <Workbench
        endpoint="/api/analyses/explain"
        submitLabel="Explain code"
        requiresAi
        buildBody={(input) => ({ ...input, depth })}
        options={() => (
          <div className="max-w-xs">
            <Field label="Explanation depth">
              {(p) => (
                <Select {...p} value={depth} onChange={(e) => setDepth(e.target.value as Depth)}>
                  <option value="BEGINNER">Beginner</option>
                  <option value="INTERMEDIATE">Intermediate</option>
                  <option value="EXPERT">Expert</option>
                </Select>
              )}
            </Field>
          </div>
        )}
      />
    </>
  );
}
