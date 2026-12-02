import { expect, historyPage, mockApi, test } from "./fixtures";

test("filters history and deletes an analysis after confirmation", async ({ authed: page }) => {
  const requested: string[] = [];
  let deleted = false;
  await mockApi(page, {
    "GET /api/analyses": async (route) => {
      requested.push(new URL(route.request().url()).search);
      const content = deleted ? historyPage.content.slice(1) : historyPage.content;
      await route.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify({ ...historyPage, content, totalElements: content.length }) });
    },
    "DELETE /api/analyses/42": async (route) => {
      deleted = true;
      await route.fulfill({ status: 204 });
    },
  });
  await page.goto("/history");
  await expect(page.getByRole("link", { name: "Greeter.java", exact: true })).toBeVisible();

  await page.getByLabel("Filter by language").selectOption("PYTHON");
  await expect.poll(() => requested.some((q) => q.includes("language=PYTHON"))).toBe(true);
  await page.getByLabel("Search analyses").fill("util");
  await expect.poll(() => requested.some((q) => q.includes("q=util"))).toBe(true);
  await page.getByRole("button", { name: "Clear" }).click();

  await page.getByRole("button", { name: "Delete Greeter.java" }).click();
  const dialog = page.getByRole("dialog", { name: "Delete analysis?" });
  await expect(dialog).toBeVisible();
  await dialog.getByRole("button", { name: "Delete" }).click();
  await expect(page.getByText('Deleted "Greeter.java"')).toBeVisible();
  await expect(page.getByRole("link", { name: "Greeter.java", exact: true })).toBeHidden();
  expect(deleted).toBe(true);
});

test("cancelling the confirmation keeps the analysis", async ({ authed: page }) => {
  let deleted = false;
  await mockApi(page, {
    "DELETE /api/analyses/42": async (route) => {
      deleted = true;
      await route.fulfill({ status: 204 });
    },
  });
  await page.goto("/history");
  await page.getByRole("button", { name: "Delete Greeter.java" }).click();
  await page.getByRole("dialog").getByRole("button", { name: "Cancel" }).click();
  await expect(page.getByRole("dialog")).toBeHidden();
  expect(deleted).toBe(false);
});
