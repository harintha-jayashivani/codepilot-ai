import type { Metadata } from "next";
import { Workbench } from "@/components/analysis/workbench";
import { PageHeader } from "@/components/ui/page-header";

export const metadata: Metadata = { title: "Bug Detection" };

export default function BugsPage() {
  return (
    <>
      <PageHeader
        title="Bug Detection"
        description="Confirmed static-analysis findings are kept separate from AI-identified potential issues."
      />
      <Workbench endpoint="/api/analyses/bugs" submitLabel="Detect bugs" requiresAi={false} />
    </>
  );
}
