# Built-in static analysis rules

Implemented in `BuiltInRuleAnalyzer` and `DuplicationDetector`. Rules run on comment-stripped
source (so commented-out code is ignored) except where marked *raw* (secrets are a leak even inside
comments). Each rule reports at most 10 occurrences per file.

| Rule | Languages | Severity | Category | Detects |
|---|---|---|---|---|
| CP-SEC-001 *(raw)* | all | High | Security | Credential-like names assigned a string literal |
| CP-SEC-002 *(raw)* | all | Critical | Security | Embedded private keys |
| CP-SEC-003 *(raw)* | all | Critical | Security | AWS / GitHub / `sk-` style access keys |
| CP-SEC-004 | all | High | Security | SQL built with string concatenation |
| CP-SEC-005 | Python | High | Security | SQL built with f-strings |
| CP-SEC-006 | JS/TS | High | Security | SQL built with template literals |
| CP-MNT-001 *(raw)* | all | Info | Maintainability | TODO / FIXME / HACK / XXX |
| CP-READ-001 | all | Low | Readability | Lines longer than 140 characters |
| CP-READ-002 | all | Low | Maintainability | Indentation deeper than 6 levels |
| CP-DUP-001 | all | Medium | Duplication | ≥ 5 consecutive duplicated statements |
| CP-JAVA-001 | Java | Medium | Error handling | Empty catch block |
| CP-JAVA-002 | Java | Medium | Error handling | Catching `Exception`/`Throwable`/`RuntimeException` |
| CP-JAVA-003 | Java | High | Bug | String compared with `==` / `!=` |
| CP-JAVA-004 | Java | Low | Error handling | `printStackTrace()` |
| CP-JAVA-005 | Java | Low | Best practice | `System.out` / `System.err` |
| CP-JAVA-006 | Java | Medium | Resource management | Stream/reader/socket created outside try-with-resources |
| CP-JAVA-007 | Java | Medium | Resource management | JDBC connection outside try-with-resources |
| CP-JAVA-008 | Java | Medium | Null safety | `x.equals(null)` |
| CP-PY-001 | Python | Medium | Error handling | Bare `except:` |
| CP-PY-002 | Python | High | Security | `eval` / `exec` |
| CP-PY-003 | Python | Medium | Bug | Mutable default argument |
| CP-PY-004 | Python | Low | Best practice | `== None` |
| CP-PY-005 | Python | Medium | Resource management | `open()` without `with` |
| CP-PY-006 | Python | High | Security | `shell=True` |
| CP-PY-007 | Python | High | Security | `pickle.load(s)` / unsafe `yaml.load` |
| CP-PY-008 | Python | Low | Maintainability | Wildcard import |
| CP-PY-009 | Python | Medium | Error handling | Handler containing only `pass` |
| CP-JS-001 | JS/TS | Medium | Bug | Loose equality `==` / `!=` |
| CP-JS-002 | JS/TS | High | Security | `eval` / `new Function` |
| CP-JS-003 | JS/TS | High | Security | `innerHTML`, `outerHTML`, `document.write`, `dangerouslySetInnerHTML` |
| CP-JS-004 | JS/TS | Low | Best practice | `console.log` / `console.debug` |
| CP-JS-005 | JS/TS | Low | Best practice | `var` declarations |
| CP-JS-006 | JS/TS | Medium | Error handling | Empty catch block |
| CP-TS-001 | TS | Low | Maintainability | `any` type |
| CP-TS-002 | TS | Low | Null safety | Non-null assertion `x!.y` |

## External tools

Enabled with environment flags and only used when the binary is on `PATH` (the backend Docker
image installs Ruff and Bandit):

| Tool | Flag | Languages | Notes |
|---|---|---|---|
| Ruff | `ANALYSIS_RUFF_ENABLED` | Python | Rule sets E, F, B, SIM, PL, UP |
| Bandit | `ANALYSIS_BANDIT_ENABLED` | Python | Security linter |
| Semgrep | `ANALYSIS_SEMGREP_ENABLED` | all | Off by default (registry rule packs need network access); configure `ANALYSIS_SEMGREP_CONFIG` |

Tools are run with `ProcessBuilder` (no shell), on a temporary copy of the code in an isolated
directory, with a scrubbed environment and a timeout. They parse code; they never execute it.
