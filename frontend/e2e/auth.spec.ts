import { expect, mockApi, test } from "./fixtures";

test("redirects unauthenticated users to login, preserving the target", async ({ page }) => {
  await page.goto("/history");
  await expect(page).toHaveURL(/\/login\?next=%2Fhistory/);
  await expect(page.getByRole("heading", { name: "Welcome back" })).toBeVisible();
});

test("validates the login form before calling the API", async ({ page }) => {
  let called = false;
  await mockApi(page, {
    "POST /api/auth/login": (route) => {
      called = true;
      return route.fulfill({ status: 200, body: "{}" });
    },
  });
  await page.goto("/login");
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page.getByText("Email is required")).toBeVisible();
  await expect(page.getByText("Password is required")).toBeVisible();
  expect(called).toBe(false);
});

test("shows API errors on failed login", async ({ page }) => {
  await mockApi(page, {
    "POST /api/auth/login": (route) =>
      route.fulfill({ status: 401, contentType: "application/json", body: JSON.stringify({ code: "INVALID_CREDENTIALS", detail: "Invalid email or password" }) }),
  });
  await page.goto("/login");
  await page.getByLabel("Email").fill("ada@example.com");
  await page.getByLabel("Password").fill("WrongPassword1");
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page.getByRole("alert").filter({ hasText: "Invalid email or password" })).toBeVisible();
});

test("logs in and lands on the dashboard with real metrics", async ({ page, context, baseURL }) => {
  await mockApi(page, {
    "POST /api/auth/login": async (route) => {
      await context.addCookies([{ name: "cp_token", value: "e2e-session", url: baseURL! }]);
      await route.fulfill({ status: 200, contentType: "application/json", body: "{}" });
    },
  });
  await page.goto("/login");
  await page.getByLabel("Email").fill("ada@example.com");
  await page.getByLabel("Password").fill("Password1234");
  await page.getByRole("button", { name: "Log in" }).click();
  await expect(page).toHaveURL(/\/dashboard$/);
  await expect(page.getByRole("heading", { name: "Welcome back, Ada" })).toBeVisible();
  await expect(page.getByText("Issues detected").locator("..").locator("..")).toContainText("23");
  await expect(page.getByRole("link", { name: "Greeter.java", exact: true })).toBeVisible();
});

test("register form validates password confirmation", async ({ page }) => {
  await mockApi(page);
  await page.goto("/register");
  await page.getByLabel("Name").fill("Ada");
  await page.getByLabel("Email").fill("ada@example.com");
  await page.getByLabel("Password", { exact: true }).fill("Password1234");
  await page.getByLabel("Confirm password").fill("Different1234");
  await page.getByRole("button", { name: "Create account" }).click();
  await expect(page.getByText("Passwords do not match")).toBeVisible();
});
