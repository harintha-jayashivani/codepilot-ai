import { afterEach, describe, expect, it, vi } from "vitest";
import { ApiError, api, errorMessage, queryString } from "./api";

function mockFetch(status: number, body?: unknown) {
  const response = new Response(body === undefined ? null : JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
  return vi.spyOn(globalThis, "fetch").mockResolvedValue(response);
}

afterEach(() => vi.restoreAllMocks());

describe("api client", () => {
  it("sends JSON and returns parsed responses", async () => {
    const fetchSpy = mockFetch(200, { id: 1 });
    await expect(api.post("/api/x", { a: 1 })).resolves.toEqual({ id: 1 });
    const [, init] = fetchSpy.mock.calls[0];
    expect(init?.method).toBe("POST");
    expect(init?.body).toBe('{"a":1}');
    expect(init?.credentials).toBe("same-origin");
  });

  it("returns undefined for 204 responses", async () => {
    mockFetch(204);
    await expect(api.delete("/api/x/1")).resolves.toBeUndefined();
  });

  it("maps problem-detail errors to ApiError with field errors", async () => {
    mockFetch(400, { code: "VALIDATION_FAILED", detail: "Request validation failed", errors: { email: "bad" } });
    const error = (await api.post("/api/auth/register", {}).catch((e: unknown) => e)) as ApiError;
    expect(error).toBeInstanceOf(ApiError);
    expect(error.code).toBe("VALIDATION_FAILED");
    expect(error.fieldErrors).toEqual({ email: "bad" });
    expect(errorMessage(error)).toBe("Request validation failed");
  });

  it("signals session expiry on 401 for non-auth endpoints", async () => {
    mockFetch(401, {});
    const listener = vi.fn();
    window.addEventListener("codepilot:unauthorized", listener);
    await api.get("/api/analyses").catch(() => undefined);
    window.removeEventListener("codepilot:unauthorized", listener);
    expect(listener).toHaveBeenCalledOnce();
  });

  it("uses a friendly message for rate limiting", async () => {
    vi.spyOn(globalThis, "fetch").mockResolvedValue(new Response("busy", { status: 429 }));
    const error = (await api.get("/api/x").catch((e: unknown) => e)) as ApiError;
    expect(error.message).toMatch(/Too many requests/);
  });
});

describe("queryString", () => {
  it("omits empty values", () => {
    expect(queryString({ q: "", type: "REVIEW", page: 0, x: undefined })).toBe("?type=REVIEW&page=0");
    expect(queryString({})).toBe("");
  });
});
