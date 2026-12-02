import { test as base, expect, type Page, type Route } from "@playwright/test";

export const user = { id: 1, email: "ada@example.com", displayName: "Ada", role: "USER", createdAt: "2026-11-01T10:00:00Z" };
export const settings = { theme: "DARK", defaultLanguage: "JAVA", storeSourceCode: true, testFrameworkJs: "VITEST" };
export const capabilities = { aiAvailable: true, aiProvider: "anthropic", aiModel: "claude-opus-5-5", githubOAuthConfigured: true, staticTools: ["codepilot-rules"], maxSourceChars: 60000 };

export const reviewResult = {
  id: 42,
  type: "REVIEW",
  language: "JAVA",
  title: "Greeter.java",
  fileName: "Greeter.java",
  sourceCode: "class Greeter {}",
  lineCount: 6,
  status: "COMPLETED",
  summary: "Readable code with one risky string comparison.",
  qualityScore: 90,
  result: { strengths: ["Small, focused class"], staticTools: ["codepilot-rules"] },
  findings: [
    { id: 1, source: "STATIC", ruleId: "CP-JAVA-003", title: "String compared with == / !=", description: "== compares references", severity: "HIGH", category: "BUG", fileName: "Greeter.java", lineStart: 3, lineEnd: 3, recommendation: "Use equals()" },
    { id: 2, source: "AI", title: "Method may return null", description: "greet returns null for empty names", severity: "MEDIUM", category: "NULL_SAFETY", fileName: "Greeter.java", lineStart: 3, lineEnd: 3, explanation: "Callers may throw NPE", recommendation: "Return an empty string", suggestedCode: 'return "";' },
  ],
  tests: [],
  messages: [],
  aiProvider: "anthropic",
  aiModel: "claude-opus-5-5",
  inputTokens: 900,
  outputTokens: 300,
  durationMs: 4200,
  followUpAvailable: true,
  createdAt: "2026-12-01T10:00:00Z",
};

export const historyPage = {
  content: [
    { id: 42, type: "REVIEW", language: "JAVA", title: "Greeter.java", fileName: "Greeter.java", status: "COMPLETED", qualityScore: 90, findingCount: 2, severityCounts: { HIGH: 1, MEDIUM: 1 }, createdAt: "2026-12-01T10:00:00Z" },
    { id: 43, type: "BUG_DETECTION", language: "PYTHON", title: "util.py", fileName: "util.py", status: "PARTIAL", qualityScore: 78, findingCount: 4, severityCounts: { HIGH: 1, MEDIUM: 3 }, createdAt: "2026-12-01T09:00:00Z" },
  ],
  page: 0,
  size: 15,
  totalElements: 2,
  totalPages: 1,
};

function trend() {
  const days = [];
  for (let i = 29; i >= 0; i--) {
    const d = new Date(Date.UTC(2026, 11, 2) - i * 86400000).toISOString().slice(0, 10);
    days.push({ date: d, analyses: i % 7 === 0 ? 2 : 0, findings: i % 7 === 0 ? 5 : 0, averageScore: i % 7 === 0 ? 82 : null });
  }
  return days;
}

export const analytics = {
  totalAnalyses: 9,
  totalFindings: 23,
  averageQualityScore: 84.5,
  repositoriesTracked: 1,
  repositoryAnalyses: 2,
  findingsBySeverity: { CRITICAL: 1, HIGH: 4, MEDIUM: 10, LOW: 6, INFO: 2 },
  findingsByCategory: { BUG: 7, SECURITY: 3, READABILITY: 5, ERROR_HANDLING: 8 },
  findingsBySource: { STATIC: 15, AI: 8 },
  analysesByLanguage: { JAVA: 4, PYTHON: 3, JAVASCRIPT: 1, TYPESCRIPT: 1, MIXED: 0 },
  analysesByType: { REVIEW: 4, BUG_DETECTION: 3, EXPLANATION: 1, TEST_GENERATION: 1, REPOSITORY: 0 },
  trend: trend(),
  topRepositories: [{ repositoryId: 5, fullName: "octo/demo", analyses: 2, lastAnalyzedAt: "2026-12-01T08:00:00Z" }],
  recentActivity: [{ id: 1, analysisId: 42, eventType: "CREATED", analysisType: "REVIEW", description: 'Reviewed "Greeter.java"', createdAt: "2026-12-01T10:00:00Z" }],
};

type Handler = (route: Route) => Promise<void> | void;

/** Mocks the API surface that the authenticated shell always needs, plus any per-test overrides. */
export async function mockApi(page: Page, overrides: Record<string, Handler> = {}) {
  const json = (body: unknown, status = 200) => (route: Route) => route.fulfill({ status, contentType: "application/json", body: JSON.stringify(body) });
  const defaults: Record<string, Handler> = {
    "GET /api/users/me": json(user),
    "GET /api/users/me/settings": json(settings),
    "PUT /api/users/me/settings": json(settings),
    "GET /api/meta/capabilities": json(capabilities),
    "GET /api/analytics": json(analytics),
    "GET /api/analyses": json(historyPage),
    "GET /api/activity": json(analytics.recentActivity),
  };
  const handlers = { ...defaults, ...overrides };
  await page.route("**/api/**", async (route) => {
    const url = new URL(route.request().url());
    const key = `${route.request().method()} ${url.pathname}`;
    const handler = handlers[key];
    if (handler) return handler(route);
    return route.fulfill({ status: 404, contentType: "application/json", body: JSON.stringify({ code: "NOT_FOUND", detail: `Unmocked ${key}` }) });
  });
}

export const test = base.extend<{ authed: Page }>({
  authed: async ({ page, context, baseURL }, provide) => {
    await context.addCookies([{ name: "cp_token", value: "e2e-session", url: baseURL! }]);
    await provide(page);
  },
});

export { expect };
