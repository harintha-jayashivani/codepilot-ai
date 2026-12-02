# CodePilot AI

**AI-powered developer productivity platform**: code review, bug detection, code explanation, unit test
generation and GitHub repository analysis, combining deterministic static analysis with large
language models.

[![CI](https://github.com/OWNER/codepilot-ai/actions/workflows/ci.yml/badge.svg)](https://github.com/OWNER/codepilot-ai/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange) ![Spring Boot 3.5](https://img.shields.io/badge/Spring%20Boot-3.5-green)
![Next.js 16](https://img.shields.io/badge/Next.js-16-black) ![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-blue)

![Dashboard](docs/screenshots/dashboard.png)

## Problem statement

Developers spend a large share of their time reading unfamiliar code, reviewing changes, chasing
bugs and writing tests. Generic AI chatbots help, but their output is unstructured, unverifiable
and mixed with guesses. Linters are precise but shallow.

CodePilot AI combines both:

* **Deterministic analysis**: a built-in rule engine plus Ruff, Bandit and (optionally) Semgrep
  produce *confirmed*, reproducible findings with exact line numbers.
* **AI interpretation**: Claude, via structured outputs, adds *potential* issues, explanations,
  fixes and tests, returned as validated JSON rather than free text.
* The two are **clearly labelled** in the API and UI, and the quality score is computed from the
  deterministic part only, so it is reproducible.

## Key features

| Module | Highlights |
|---|---|
| Authentication | Registration, login/logout, BCrypt, JWT in an HttpOnly cookie, profile, password change, account deletion, settings |
| AI code review | Java, Python, JavaScript, TypeScript; Monaco editor or file upload; findings with title, severity, category, lines, explanation, fix and suggested code |
| Bug detection | Null risks, unhandled exceptions, logic errors, unsafe input, resource leaks; static findings are confirmed and AI findings are potential; the AI also assesses each static finding |
| Code explanation | Overview, line-by-line, functions, algorithm & complexity, execution flow, dependencies; follow-up questions keep context |
| Test generation | JUnit 5 + Mockito, pytest, Jest or Vitest; normal, edge, boundary, invalid-input and exception cases; copyable per test or as a complete file; never executed |
| GitHub integration | OAuth (least-privilege scopes, private access on request), repository selection, file tree with secrets hidden, multi-file analysis, repository-level summary, history per repository |
| Analytics | Totals, severity/category/source/language/type breakdowns, daily trends, repository statistics; every number comes from stored data |
| History | Search, filter by type/language/date, pagination, detail view, delete with confirmation |

## Screenshots

| Analysis detail | Analytics |
|---|---|
| ![Analysis detail](docs/screenshots/detail.png) | ![Analytics](docs/screenshots/analytics.png) |

| Code review |
|---|
| ![Code review](docs/screenshots/review.png) |

> The screenshots were taken with no AI key configured, which shows the graceful "static results
> only" mode. With `ANTHROPIC_API_KEY` set, AI findings, strengths and follow-up chat appear as well.

## Technology stack

| Layer | Technologies |
|---|---|
| Frontend | Next.js 16 (App Router), React 19, TypeScript, Tailwind CSS 4, Monaco Editor, Recharts, Lucide |
| Backend | Java 21, Spring Boot 3.5 (Web, Security, Data JPA, Validation, Actuator), springdoc-openapi, JJWT, Maven |
| AI | Anthropic Java SDK, Claude (`claude-opus-5-5` by default) with structured outputs, behind an `AiProvider` interface |
| Static analysis | Built-in rule engine and duplication detector, Ruff, Bandit, Semgrep (optional) |
| Data | PostgreSQL 17, Flyway migrations |
| Testing | JUnit 5, Mockito, Spring MockMvc, Testcontainers, Vitest, Testing Library, Playwright |
| DevOps | Docker, Docker Compose, GitHub Actions (build, tests, coverage, audit, gitleaks), Dependabot |

## Architecture overview

```mermaid
flowchart LR
    User([Developer]) --> FE[Next.js<br/>BFF proxy]
    FE -->|/api/*, HttpOnly cookie| BE[Spring Boot API]
    BE --> DB[(PostgreSQL)]
    BE --> AI[Claude API]
    BE --> GH[GitHub API]
    BE --> SA[Ruff · Bandit · Semgrep]
```

A modular monolith with feature packages (`user`, `ai`, `analysis`, `github`, `analytics`, …).
The frontend proxies `/api/*` to the backend at runtime, so tokens and keys never reach the browser.
See **[docs/architecture.md](docs/architecture.md)** for package, sequence and ER diagrams, and the
design decisions.

## Project structure

```
.
├── backend/                     Spring Boot API
│   ├── src/main/java/com/codepilot/
│   │   ├── config/              properties, security, OpenAPI, capabilities
│   │   ├── security/            JWT, cookies, rate limiting, token encryption
│   │   ├── exception/           problem-details error handling
│   │   ├── user/                auth, profile, settings
│   │   ├── ai/                  AiProvider, Anthropic implementation, prompts, validation
│   │   ├── analysis/            review, bugs, explanation, tests, history, scoring
│   │   │   └── staticanalysis/  rule engine, duplication, Ruff/Bandit/Semgrep adapters
│   │   ├── github/              OAuth, repositories, tree, repository analysis
│   │   └── analytics/           aggregations
│   ├── src/main/resources/
│   │   ├── db/migration/        Flyway SQL
│   │   └── prompts/             prompt templates
│   └── src/test/                unit + Testcontainers integration tests
├── frontend/                    Next.js app
│   ├── src/app/                 routes ((auth), (app), api proxy)
│   ├── src/components/          UI, analysis, charts, layout
│   ├── src/lib/                 API client, hooks, types, validation
│   └── e2e/                     Playwright tests (mocked API)
├── docs/                        architecture, API, security, scoring, rules
├── docker-compose.yml
└── .github/workflows/ci.yml
```

## Getting started

### Prerequisites

* Docker + Docker Compose (simplest), **or** Java 21, Maven 3.9+, Node.js 22 and PostgreSQL 17
* Optional: an [Anthropic API key](https://console.anthropic.com/) and a
  [GitHub OAuth app](https://github.com/settings/developers)

### Environment variables

```bash
cp .env.example .env
```

| Variable | Required | Description |
|---|---|---|
| `POSTGRES_PASSWORD` | yes | Database password |
| `JWT_SECRET` | yes | Base64, ≥ 32 bytes: `openssl rand -base64 48` |
| `TOKEN_ENCRYPTION_KEY` | yes | Base64, exactly 32 bytes: `openssl rand -base64 32` |
| `ANTHROPIC_API_KEY` | for AI features | Without it, review/bug detection return static results only; explanation and test generation are unavailable |
| `AI_MODEL`, `AI_EFFORT` | no | Defaults `claude-opus-5-5`, `medium` |
| `AI_TIMEOUT_SECONDS`, `AI_MAX_INPUT_CHARS` | no | Defaults 120 s, 60 000 characters |
| `GITHUB_CLIENT_ID`, `GITHUB_CLIENT_SECRET` | for GitHub OAuth | Public repositories work without them |
| `GITHUB_REDIRECT_URI` | with OAuth | Must equal the OAuth app's callback URL, e.g. `http://localhost:3000/api/github/oauth/callback` |
| `FRONTEND_URL` | with OAuth | Where users land after connecting GitHub |
| `COOKIE_SECURE` | production | `true` when served over HTTPS |
| `CORS_ALLOWED_ORIGINS` | no | Only needed if a browser calls the API directly |
| `ANALYSIS_RUFF_ENABLED`, `ANALYSIS_BANDIT_ENABLED`, `ANALYSIS_SEMGREP_ENABLED` | no | External analysers |
| `DB_PORT`, `BACKEND_PORT`, `FRONTEND_PORT` | no | Host ports for Docker Compose |

**GitHub OAuth app setup:** create an OAuth App, set *Homepage URL* to `http://localhost:3000` and
*Authorization callback URL* to `http://localhost:3000/api/github/oauth/callback`, then copy the
client id and secret into `.env`.

### Run with Docker Compose

```bash
docker compose up --build
```

* App: <http://localhost:3000>
* API + Swagger UI: <http://localhost:8080/swagger-ui.html>

### Run locally (development)

```bash
# 1. Database
docker compose up -d db

# 2. Backend (reads variables from the environment)
cd backend
set -a && source ../.env && set +a
mvn spring-boot:run

# 3. Frontend (in another terminal)
cd frontend
npm install
BACKEND_URL=http://localhost:8080 npm run dev
```

### Database setup

There is nothing to do manually: Flyway applies `backend/src/main/resources/db/migration` on startup and
Hibernate validates the schema. To reset local data: `docker compose down -v`.

## API documentation

* Swagger UI: `/swagger-ui.html`, OpenAPI: `/v3/api-docs`
* Endpoint overview and error codes: **[docs/api.md](docs/api.md)**

## Testing

```bash
# Backend: unit tests + Testcontainers integration tests (needs Docker) + JaCoCo report
cd backend && mvn verify
# coverage: backend/target/site/jacoco/index.html

# Frontend
cd frontend
npm run lint && npm run typecheck
npm test                 # Vitest unit/component tests
npm run build
npx playwright install chromium
npm run test:e2e         # Playwright, all API calls mocked
```

External services are never called in automated tests: a stub `AiProvider` replaces Claude, the
`GitHubClient` is mocked, and Playwright intercepts every `/api/*` request.

| Suite | Count | Covers |
|---|---|---|
| Backend unit | 94 | rules, duplication, comment stripping, tool-output parsing, scoring, redaction, AI validation, prompt fencing, JWT, encryption, rate limiting, orchestration |
| Backend integration | 20 | auth & validation, profile/settings, review/bugs/explain/tests/follow-up, AI error → HTTP mapping, history filters, IDOR protection, analytics, GitHub selection/tree/analysis/OAuth state |
| Frontend unit/component | 35 | API client, validation, formatting, findings filtering, safe Markdown, login form, upload validation, confirm dialog |
| Frontend E2E | 11 | auth redirects & login, upload → review → AI/static filtering, AI error display, history filter & delete confirmation, analytics table view |

> **Rancher Desktop / non-default Docker sockets:** Testcontainers may need
> `DOCKER_HOST=unix://$HOME/.rd/docker.sock` and `TESTCONTAINERS_DOCKER_SOCKET_OVERRIDE=/var/run/docker.sock`.

## Security

Code is never executed, likely secrets are redacted before AI processing and storage, GitHub tokens
are encrypted and never leave the backend, and every query is scoped to its owner. Details:
**[docs/security.md](docs/security.md)**.

## Quality score

`score = clamp(round(100 − Σ weight(severity) / (max(lines,100)/100)), 0, 100)` over deterministic
findings only. Methodology and examples: **[docs/quality-score.md](docs/quality-score.md)**.
Static rule catalogue: **[docs/static-analysis-rules.md](docs/static-analysis-rules.md)**.

## Future enhancements

* Streaming AI responses (Server-Sent Events) for long analyses
* Pull-request reviews via a GitHub App with inline comments
* More languages (Go, C#, Kotlin) with matching static analysers
* Redis-backed rate limiting and refresh tokens with revocation for multi-instance deployments
* Background job queue for large repository analyses
* Additional AI providers behind the existing `AiProvider` interface
* Team workspaces and shared analyses
