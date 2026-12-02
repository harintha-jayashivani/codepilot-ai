import { expect, mockApi, test } from "./fixtures";

test("renders analytics from API data with an accessible table view", async ({ authed: page }) => {
  await mockApi(page);
  await page.goto("/analytics");
  await expect(page.getByRole("heading", { name: "Analytics" })).toBeVisible();
  await expect(page.getByText("Confirmed (static)").locator("..").locator("..")).toContainText("15");

  const severityCard = page.getByRole("region", { name: "Issues by severity" });
  await severityCard.getByRole("button", { name: "Show data table" }).click();
  await expect(severityCard.getByRole("table")).toContainText("Medium");
  await expect(severityCard.getByRole("table")).toContainText("10");
  await expect(page.getByRole("link", { name: "octo/demo" })).toBeVisible();
});
