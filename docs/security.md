# Security notes

| Concern | Implementation |
|---|---|
| Password storage | BCrypt (cost 12). Login uses a constant-time dummy hash for unknown emails to avoid user enumeration. |
| Session | HS384 JWT (issuer + audience checked) in an `HttpOnly`, `SameSite=Lax` cookie (`Secure` via `COOKIE_SECURE`). Bearer tokens are also accepted for API clients. |
| CSRF | All state-changing endpoints are non-GET; `SameSite=Lax` prevents the cookie from being sent on cross-site POST/PUT/DELETE. |
| Authorisation / IDOR | Every analysis and repository query is scoped by owner (`findByIdAndUserId`); another user's id returns 404. Covered by integration tests. |
| Rate limiting | Token buckets per user (or IP): auth 10/min, AI-backed endpoints 15/min, other API calls 120/min. In-memory — use Redis for multiple instances. |
| Input validation | Bean Validation on all DTOs; source size limit, binary detection, file-name whitelist and extension/language match. |
| Untrusted code → AI | Code is wrapped in boundary markers containing a random nonce, line-numbered, and the system prompt instructs the model to treat it as data. Follow-up questions are fenced the same way. |
| AI output | Structured output parsed into records, then validated: required fields, enum coercion, line clamping, size limits, item caps. Invalid output → 502 and nothing is stored. |
| Secrets in code | Likely secrets are redacted before being sent to the AI provider or stored. Static rules flag them by location only. |
| GitHub tokens | Least-privilege scopes (`read:user`, `repo` only when private access is requested). Stored AES-256-GCM encrypted (`TOKEN_ENCRYPTION_KEY`), never returned by any endpoint, revoked at GitHub on disconnect. OAuth `state` is a signed, short-lived JWT bound to the user. |
| Repository content | Sensitive paths (`.env*`, keys, credentials, tfstate, …) are hidden and refused; vendored/build directories ignored; path traversal rejected; per-file and per-request limits; contents never persisted. |
| Code execution | User code is never executed. External analysers are run without a shell on temp copies with a timeout. Generated tests are displayed only. |
| Headers | `X-Content-Type-Options`, `X-Frame-Options: DENY`, `Referrer-Policy` on both tiers. |
| Errors | RFC 9457 problem details; stack traces and internal messages are never returned. |
| Secrets in git | `.env` is git-ignored, `.env.example` has placeholders only, CI runs gitleaks. |
