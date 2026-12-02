import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { Markdown } from "@/components/ui/markdown";

describe("Markdown", () => {
  it("renders code fences, lists and inline code", () => {
    const { container } = render(<Markdown text={"Use `equals` here.\n\n- one\n- **two**\n\n```java\nString a = b;\n```"} />);
    expect(screen.getByText("equals").tagName).toBe("CODE");
    expect(screen.getAllByRole("listitem")).toHaveLength(2);
    expect(screen.getByText("two").tagName).toBe("STRONG");
    expect(container.querySelector("pre code")?.textContent).toBe("String a = b;");
  });

  it("never injects HTML from model output", () => {
    const { container } = render(<Markdown text={'<img src=x onerror="alert(1)"> <script>alert(1)</script>'} />);
    expect(container.querySelector("img")).toBeNull();
    expect(container.querySelector("script")).toBeNull();
    expect(container.textContent).toContain("<img src=x");
  });
});
