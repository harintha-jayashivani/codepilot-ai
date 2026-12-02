import type { Metadata } from "next";
import { Workbench } from "@/components/analysis/workbench";
import { PageHeader } from "@/components/ui/page-header";

export const metadata: Metadata = { title: "Code Review" };

export default function ReviewPage() {
  return (
    <>
      <PageHeader
        title="Code Review"
        description="Readability, maintainability, potential bugs, performance and duplication — with concrete recommendations."
      />
      <Workbench endpoint="/api/analyses/review" submitLabel="Review code" requiresAi={false} />
    </>
  );
}
