import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { describe, expect, it, vi } from "vitest";
import { CodeInputPanel } from "@/components/analysis/code-input-panel";

vi.mock("next/dynamic", () => ({ default: () => () => <div data-testid="monaco" /> }));

describe("CodeInputPanel", () => {
  it("rejects unsupported uploads", async () => {
    const user = userEvent.setup({ applyAccept: false });
    render(<CodeInputPanel submitLabel="Review" submitting={false} onSubmit={vi.fn()} />);
    await user.upload(screen.getByTestId("file-input"), new File(["echo hi"], "run.sh", { type: "text/x-sh" }));
    expect(screen.getByRole("alert")).toHaveTextContent(/Unsupported file type/);
  });

  it("loads an uploaded file, detects its language and submits it", async () => {
    const onSubmit = vi.fn();
    const user = userEvent.setup();
    render(<CodeInputPanel submitLabel="Review" submitting={false} onSubmit={onSubmit} />);
    await user.upload(screen.getByTestId("file-input"), new File(["def f():\n    return 1\n"], "util.py", { type: "text/x-python" }));
    expect(screen.getByText("util.py")).toBeInTheDocument();
    expect(screen.getByLabelText("Language")).toHaveValue("PYTHON");
    await user.click(screen.getByRole("button", { name: "Review" }));
    expect(onSubmit).toHaveBeenCalledWith({ language: "PYTHON", code: "def f():\n    return 1\n", fileName: "util.py", title: undefined });
  });

  it("requires code before submitting", async () => {
    const onSubmit = vi.fn();
    const user = userEvent.setup();
    render(<CodeInputPanel submitLabel="Review" submitting={false} onSubmit={onSubmit} />);
    await user.click(screen.getByRole("button", { name: "Review" }));
    expect(screen.getByRole("alert")).toHaveTextContent(/Paste some code/);
    expect(onSubmit).not.toHaveBeenCalled();
  });
});
