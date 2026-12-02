import type { NextRequest } from "next/server";

/**
 * Backend-for-frontend proxy. The browser only ever talks to this origin; requests are forwarded
 * to the Spring Boot API at runtime (BACKEND_URL), so the HttpOnly session cookie stays first-party
 * and no API keys or tokens are ever exposed to client-side code.
 */
const BACKEND_URL = process.env.BACKEND_URL ?? "http://localhost:8080";

const FORWARDED_REQUEST_HEADERS = ["content-type", "accept", "cookie", "authorization", "user-agent"];
const FORWARDED_RESPONSE_HEADERS = ["content-type", "location", "retry-after", "cache-control", "content-disposition"];

async function forward(request: NextRequest, ctx: RouteContext<"/api/[...path]">): Promise<Response> {
  const { path } = await ctx.params;
  const target = new URL(`/api/${path.map(encodeURIComponent).join("/")}${request.nextUrl.search}`, BACKEND_URL);

  const headers = new Headers();
  for (const name of FORWARDED_REQUEST_HEADERS) {
    const value = request.headers.get(name);
    if (value) headers.set(name, value);
  }
  const clientIp = request.headers.get("x-forwarded-for")?.split(",")[0]?.trim();
  if (clientIp) headers.set("x-forwarded-for", clientIp);

  const hasBody = !["GET", "HEAD"].includes(request.method);
  let upstream: Response;
  try {
    upstream = await fetch(target, {
      method: request.method,
      headers,
      body: hasBody ? await request.arrayBuffer() : undefined,
      redirect: "manual",
      cache: "no-store",
    });
  } catch {
    return Response.json(
      { title: "Bad Gateway", status: 502, code: "BACKEND_UNREACHABLE", detail: "The CodePilot API is unreachable." },
      { status: 502 },
    );
  }

  const responseHeaders = new Headers();
  for (const name of FORWARDED_RESPONSE_HEADERS) {
    const value = upstream.headers.get(name);
    if (value) responseHeaders.set(name, value);
  }
  for (const cookie of upstream.headers.getSetCookie()) {
    responseHeaders.append("set-cookie", cookie);
  }
  return new Response(upstream.status === 204 ? null : upstream.body, {
    status: upstream.status,
    headers: responseHeaders,
  });
}

export const GET = forward;
export const POST = forward;
export const PUT = forward;
export const DELETE = forward;
