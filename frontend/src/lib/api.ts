/**
 * Thin fetch wrapper for the CodePilot API. All calls go to the same origin (/api/*), which the
 * Next.js route handler forwards to the backend. Credentials travel in an HttpOnly cookie.
 */
export class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string,
    public readonly fieldErrors: Record<string, string> = {},
  ) {
    super(message);
    this.name = "ApiError";
  }
}

type Method = "GET" | "POST" | "PUT" | "DELETE";

export async function parseError(response: Response): Promise<ApiError> {
  let body: { detail?: string; code?: string; errors?: Record<string, string> } = {};
  try {
    body = await response.json();
  } catch {
    // non-JSON error body
  }
  const fallback =
    response.status === 401
      ? "Your session has expired. Please log in again."
      : response.status === 429
        ? "Too many requests. Please wait a moment and try again."
        : `Request failed (${response.status})`;
  return new ApiError(response.status, body.code ?? "HTTP_" + response.status, body.detail ?? fallback, body.errors ?? {});
}

async function request<T>(method: Method, path: string, body?: unknown): Promise<T> {
  const response = await fetch(path, {
    method,
    credentials: "same-origin",
    headers: body === undefined ? { Accept: "application/json" } : { "Content-Type": "application/json", Accept: "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
  if (!response.ok) {
    const error = await parseError(response);
    if (response.status === 401 && typeof window !== "undefined" && !path.startsWith("/api/auth/")) {
      window.dispatchEvent(new CustomEvent("codepilot:unauthorized"));
    }
    throw error;
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return (await response.json()) as T;
}

export const api = {
  get: <T>(path: string) => request<T>("GET", path),
  post: <T>(path: string, body?: unknown) => request<T>("POST", path, body ?? {}),
  put: <T>(path: string, body: unknown) => request<T>("PUT", path, body),
  delete: <T = void>(path: string, body?: unknown) => request<T>("DELETE", path, body),
};

export function errorMessage(error: unknown): string {
  if (error instanceof ApiError) return error.message;
  if (error instanceof Error) return error.message;
  return "Something went wrong";
}

export function queryString(params: Record<string, string | number | undefined | null>): string {
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(params)) {
    if (value !== undefined && value !== null && value !== "") search.set(key, String(value));
  }
  const s = search.toString();
  return s ? `?${s}` : "";
}
