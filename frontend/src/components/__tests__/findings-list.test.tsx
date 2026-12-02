import { render, screen, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it } from "vitest";
import { FindingsList } from "@/components/analysis/findings-list";
import type { Finding } from "@/lib/types";

const findings: Finding[] = [
  { id: 1, source: "STATIC", ruleId: "CP-JAVA-003", title: "String compared with ==", description: "Reference comparison", severity: "HIGH", category: "BUG", lineStart: 4, recommendation: "Use equals" },
  { id: 2, source: "AI", title: "Possible null return", description: "greet may return null", severity: "MEDIUM", category: "NULL_SAFETY", lineStart: 7, suggestedCode: "return \"\";" },
  { id: 3, source: "STATIC", ruleId: "CP-JAVA-005", title: "Console output", description: "Use a logger", severity: "LOW", category: "BEST_PRACTICE" },
];

describe("FindingsList", () => {
  it("separates confirmed static findings from AI potential issues", async () => {
    const user = userEvent.setup();
    render(<FindingsList findings={findings} />);
    const list = screen.getByRole("list", { name: "Findings" });
    expect(within(list).getAllByRole("listitem")).toHaveLength(3);

    await user.click(screen.getByRole("tab", { name: /Potential \(AI\)/ }));
    expect(within(list).getAllByRole("listitem")).toHaveLength(1);
    expect(screen.getByText("Possible null return")).toBeInTheDocument();
    expect(screen.getByText(/model-generated potential issues/)).toBeInTheDocument();

    await user.click(screen.getByRole("tab", { name: /Confirmed \(static\)/ }));
    expect(within(list).getAllByRole("listitem")).toHaveLength(2);
  });

  it("orders by severity and filters by severity", async () => {
    const user = userEvent.setup();
    render(<FindingsList findings={findings} />);
    const titles = screen.getAllByText(/String compared|Possible null|Console output/).map((el) => el.textContent);
    expect(titles).toEqual(["String compared with ==", "Possible null return", "Console output"]);

    await user.click(screen.getByRole("button", { name: "Low" }));
    expect(screen.queryByText("String compared with ==")).not.toBeInTheDocument();
    expect(screen.getByText("Console output")).toBeInTheDocument();
  });

  it("expands a finding to show the recommendation and suggested code", async () => {
    const user = userEvent.setup();
    render(<FindingsList findings={findings} />);
    await user.click(screen.getByRole("button", { name: /Possible null return/ }));
    expect(screen.getByText("Suggested code")).toBeInTheDocument();
    expect(screen.getByText('return "";')).toBeInTheDocument();
  });

  it("shows an empty state when filters match nothing", async () => {
    const user = userEvent.setup();
    render(<FindingsList findings={findings} />);
    await user.click(screen.getByRole("button", { name: "Critical" }));
    expect(screen.getByText("No findings match")).toBeInTheDocument();
  });
});
