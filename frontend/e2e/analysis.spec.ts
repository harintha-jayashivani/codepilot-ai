import { expect, mockApi, reviewResult, test } from "./fixtures";

test("reviews an uploaded file and distinguishes static from AI findings", async ({ authed: page }) => {
  let submitted: Record<string, unknown> | null = null;
  await mockApi(page, {
    "POST /api/analyses/review": async (route) => {
      submitted = route.request().postDataJSON();
      await route.fulfill({ status: 201, contentType: "application/json", body: JSON.stringify(reviewResult) });
    },
  });
  await page.goto("/review");
  await page.getByTestId("file-input").setInputFiles({
    name: "Greeter.java",
    mimeType: "text/x-java",
    buffer: Buffer.from('class Greeter {\n  String greet(String n) {\n    if (n == "") return null;\n    return n;\n  }\n}\n'),
  });
  await expect(page.getByText("Loaded")).toContainText("Greeter.java");
  await page.getByRole("button", { name: "Review code" }).click();

  const result = page.getByTestId("analysis-result");
  await expect(result.getByText("Readable code with one risky string comparison.")).toBeVisible();
  await expect(result.getByText("Small, focused class")).toBeVisible();
  expect(submitted).toMatchObject({ language: "JAVA", fileName: "Greeter.java" });

  await result.getByRole("tab", { name: /Potential \(AI\)/ }).click();
  await expect(result.getByText("Method may return null")).toBeVisible();
  await expect(result.getByText("String compared with == / !=")).toBeHidden();
  await result.getByRole("button", { name: /Method may return null/ }).click();
  await expect(result.getByText("Suggested code")).toBeVisible();

  await expect(page.getByRole("heading", { name: "Ask a follow-up question" })).toBeVisible();
});

test("rejects unsupported uploads client-side", async ({ authed: page }) => {
  await mockApi(page);
  await page.goto("/bugs");
  await page.getByTestId("file-input").setInputFiles({ name: "deploy.sh", mimeType: "text/x-sh", buffer: Buffer.from("rm -rf /") });
  await expect(page.getByRole("alert").filter({ hasText: "Unsupported file type" })).toBeVisible();
});

test("shows a clear error when the AI provider fails", async ({ authed: page }) => {
  await mockApi(page, {
    "POST /api/analyses/explain": (route) =>
      route.fulfill({ status: 429, contentType: "application/json", body: JSON.stringify({ code: "AI_RATE_LIMITED", detail: "AI provider rate limit reached. Please retry shortly." }) }),
  });
  await page.goto("/explain");
  await page.getByLabel("Plain text editor").check();
  await page.getByLabel("Source code").fill("def f(x):\n    return x\n");
  await page.getByRole("button", { name: "Explain code" }).click();
  await expect(page.getByText("AI provider rate limit reached. Please retry shortly.")).toBeVisible();
});
