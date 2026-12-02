# Architecture

CodePilot AI is a **modular monolith**: one Spring Boot service with feature packages, a Next.js
frontend that acts as a thin backend-for-frontend (BFF), and PostgreSQL.

## System context

```mermaid
flowchart LR
    User([Developer]) -->|HTTPS| FE[Next.js frontend<br/>App Router · React 19]
    FE -->|/api/* proxy<br/>HttpOnly cookie| BE[Spring Boot API<br/>Java 21]
    BE -->|JPA / Flyway| DB[(PostgreSQL)]
    BE -->|Messages API<br/>structured outputs| AI[Anthropic Claude]
    BE -->|REST + OAuth| GH[GitHub]
    BE -->|subprocess, no shell| SA[Ruff · Bandit · Semgrep]
```

* The browser only talks to the Next.js origin. `src/app/api/[...path]/route.ts` forwards `/api/*`
  to the backend at runtime (`BACKEND_URL`), so the session cookie is first-party and no secret
  (AI key, GitHub token) ever reaches client code.
* `src/proxy.ts` (Next.js 16 "Proxy", formerly middleware) performs *optimistic* route protection
  based on cookie presence. Real authorisation happens in the backend on every request.

## Backend packages

```mermaid
flowchart TB
    subgraph web[HTTP layer]
      AC[AuthController] & UC[UserController] & ANC[AnalysisController] & HC[HistoryController] & GHC[GitHubController] & ANL[AnalyticsController] & MC[MetaController]
    end
    subgraph svc[Services]
      AS[AuthService / UserService]
      ANS[AnalysisService]
      HS[HistoryService]
      GHS[GitHubService]
      ALS[AnalyticsService]
    end
    subgraph core[Shared domain]
      SAS[StaticAnalysisService] --> R1[BuiltInRuleAnalyzer] & R2[DuplicationDetector] & R3[Ruff / Bandit / Semgrep adapters]
      AIS[AiService] --> PB[PromptBuilder] & AV[AiResponseValidator] & AP[[AiProvider interface]]
      AP --> ANT[AnthropicAiProvider]
      QS[QualityScoreCalculator] & SR[SecretRedactor] & SP[SourceCodePolicy]
    end
    ANC --> ANS --> SAS & AIS & QS & SR & SP
    GHC --> GHS --> SAS & AIS & GC[GitHubClient] & TE[TokenEncryptor]
    HC --> HS
    ANL --> ALS
    svc --> REPO[(Spring Data JPA repositories)]
```

| Package | Responsibility |
|---|---|
| `config` | Typed `@ConfigurationProperties`, Spring Security, CORS, OpenAPI, capabilities endpoint |
| `security` | JWT issuing/validation, HttpOnly cookie handling, token-bucket rate limiting, AES-GCM token encryption |
| `exception` | `ApiException` hierarchy and a global RFC 9457 problem-details handler |
| `user` | Registration, login, profile, password change, account deletion, settings |
| `ai` | Provider abstraction, prompt templates, Anthropic implementation, response validation |
| `analysis` | Review, bug detection, explanation, test generation, follow-ups, history, scoring |
| `analysis.staticanalysis` | Deterministic analysers and external tool adapters |
| `github` | OAuth flow, repository selection, tree browsing, multi-file analysis |
| `analytics` | Aggregations over persisted analyses |

## Request flow: code review

```mermaid
sequenceDiagram
    participant B as Browser
    participant N as Next.js BFF
    participant A as AnalysisService
    participant S as StaticAnalysisService
    participant L as AiService → Claude
    participant D as PostgreSQL
    B->>N: POST /api/analyses/review (cookie)
    N->>A: forward
    A->>A: validate size/extension, normalise, redact secrets
    A->>S: run deterministic analysers
    S-->>A: STATIC findings (+ tools used)
    A->>L: prompt (code fenced as untrusted, numbered lines) + static findings
    alt AI succeeds
        L-->>A: JSON matching schema
        A->>A: validate & normalise (clamp lines, coerce enums, cap sizes)
    else timeout / rate limit / provider error
        A->>A: status = PARTIAL, keep static results
    end
    A->>D: persist analysis, findings, activity (one transaction)
    A-->>B: 201 AnalysisDetailResponse
```

AI calls are made **outside** database transactions; persistence happens afterwards in a single
short transaction (`TransactionTemplate`).

## Data model

```mermaid
erDiagram
    users ||--|| user_settings : has
    users ||--o{ connected_accounts : links
    users ||--o{ repositories : selects
    users ||--o{ code_analyses : owns
    users ||--o{ analysis_history : logs
    repositories |o--o{ code_analyses : "analysed in"
    code_analyses ||--o{ analysis_findings : contains
    code_analyses ||--o{ generated_tests : contains
    code_analyses ||--o{ analysis_messages : "follow-ups"
    code_analyses |o--o{ analysis_history : references
```

* `code_analyses.result_json` (`jsonb`) holds the type-specific payload (explanation sections,
  test-file metadata, repository summary); findings and tests are normalised into their own tables
  so they can be aggregated by severity/category.
* `analysis_history` is an activity log; `analysis_id` is `ON DELETE SET NULL` so deletions remain
  visible in the timeline.
* Repository file contents are never stored. Submitted snippets are stored only when the user's
  `store_source_code` setting is on, and always after secret redaction.
* Schema is managed by Flyway (`backend/src/main/resources/db/migration`); Hibernate runs with
  `ddl-auto=validate`.

## Key design decisions

| Decision | Rationale |
|---|---|
| Modular monolith | One deployable keeps the portfolio project simple while packages keep boundaries clear. |
| `AiProvider` interface | Business logic depends on an abstraction; providers are selected by `AI_PROVIDER`. Tests use a stub provider. |
| Structured outputs into Java records | The SDK derives a JSON schema from the record type, so responses are machine-readable; `AiResponseValidator` still treats them as untrusted. |
| Static + AI, clearly labelled | Deterministic findings are reproducible; AI findings are "potential". The UI separates them. |
| Score from static findings only | Guarantees the same code always gets the same score. See [quality-score.md](quality-score.md). |
| JWT in HttpOnly SameSite=Lax cookie | No token in JS-accessible storage; non-GET endpoints are not reachable cross-site with the cookie. |
| BFF proxy route instead of `rewrites` | Backend URL is a runtime setting, cookies/redirects pass through unchanged. |
