# REST API

Interactive documentation: **Swagger UI** at `http://localhost:8080/swagger-ui.html`, OpenAPI JSON at
`/v3/api-docs`. Errors use RFC 9457 problem details with an additional `code` field.

| Method | Path | Description |
|---|---|---|
| POST | `/api/auth/register` | Create account, sets session cookie |
| POST | `/api/auth/login` | Log in, sets session cookie |
| POST | `/api/auth/logout` | Clear session cookie |
| GET / PUT / DELETE | `/api/users/me` | Profile; delete requires password |
| PUT | `/api/users/me/password` | Change password |
| GET / PUT | `/api/users/me/settings` | Theme, default language, source storage, JS test framework |
| POST | `/api/analyses/review` | AI code review + static analysis |
| POST | `/api/analyses/bugs` | Bug detection (static confirmed + AI potential) |
| POST | `/api/analyses/explain` | Code explanation |
| POST | `/api/analyses/tests` | Unit test generation |
| POST | `/api/analyses/{id}/messages` | Follow-up question with context |
| GET | `/api/analyses` | Search history: `q`, `type`, `language`, `from`, `to`, `repositoryId`, `page`, `size` |
| GET / DELETE | `/api/analyses/{id}` | Analysis detail / delete |
| GET | `/api/activity` | Recent activity timeline |
| GET | `/api/analytics?days=30` | Aggregated statistics |
| GET | `/api/github/status` | Connection status (no token) |
| POST | `/api/github/oauth/authorize?privateAccess=` | Returns GitHub authorisation URL |
| GET | `/api/github/oauth/callback` | OAuth redirect target |
| DELETE | `/api/github/connection` | Disconnect and revoke |
| GET | `/api/github/remote-repos` | Repositories of the connected account |
| GET / POST | `/api/github/repos` | Selected repositories / select `owner/name` |
| DELETE | `/api/github/repos/{id}` | Remove selection |
| GET | `/api/github/repos/{id}/tree` | File tree (sensitive files hidden) |
| POST | `/api/github/repos/{id}/analyze` | Analyse `{ "paths": [...] }` |
| GET | `/api/meta/capabilities` | Which optional integrations are configured |

### Error codes worth handling

| HTTP | `code` | Meaning |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Field errors in `errors` |
| 401 | `INVALID_CREDENTIALS` / — | Bad login / missing or expired session |
| 404 | `NOT_FOUND` | Missing **or not owned** resource |
| 413 | `SOURCE_TOO_LARGE`, `AI_INPUT_TOO_LARGE` | Input too big |
| 429 | `RATE_LIMITED`, `AI_RATE_LIMITED`, `GITHUB_RATE_LIMITED` | Back off and retry |
| 502 | `AI_INVALID_RESPONSE`, `AI_REFUSED`, `GITHUB_ERROR` | Upstream produced unusable output |
| 503 | `AI_NOT_CONFIGURED`, `AI_UNAVAILABLE`, `GITHUB_NOT_CONFIGURED` | Integration missing or down |
| 504 | `AI_TIMEOUT` | Provider timed out |

Review and bug detection degrade gracefully: if the AI stage fails, they still return `201` with
`status: "PARTIAL"`, the static findings, and `errorMessage`.
