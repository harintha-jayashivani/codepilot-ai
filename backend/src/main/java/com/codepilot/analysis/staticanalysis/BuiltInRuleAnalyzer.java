package com.codepilot.analysis.staticanalysis;

import static com.codepilot.common.FindingCategory.BEST_PRACTICE;
import static com.codepilot.common.FindingCategory.BUG;
import static com.codepilot.common.FindingCategory.ERROR_HANDLING;
import static com.codepilot.common.FindingCategory.MAINTAINABILITY;
import static com.codepilot.common.FindingCategory.NULL_SAFETY;
import static com.codepilot.common.FindingCategory.READABILITY;
import static com.codepilot.common.FindingCategory.RESOURCE_MANAGEMENT;
import static com.codepilot.common.FindingCategory.SECURITY;
import static com.codepilot.common.Language.JAVA;
import static com.codepilot.common.Language.JAVASCRIPT;
import static com.codepilot.common.Language.PYTHON;
import static com.codepilot.common.Language.TYPESCRIPT;
import static com.codepilot.common.Severity.CRITICAL;
import static com.codepilot.common.Severity.HIGH;
import static com.codepilot.common.Severity.INFO;
import static com.codepilot.common.Severity.LOW;
import static com.codepilot.common.Severity.MEDIUM;

import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import org.springframework.stereotype.Component;

/**
 * Built-in deterministic rule set covering Java, Python, JavaScript and TypeScript.
 * Rules are intentionally conservative; each one is documented in docs/static-analysis-rules.md.
 */
@Component
public class BuiltInRuleAnalyzer implements StaticAnalyzer {

    static final int MAX_PER_RULE = 10;
    static final int MAX_LINE_LENGTH = 140;
    static final int MAX_INDENT = 24;

    private static final Set<Language> ALL = Set.of(JAVA, PYTHON, JAVASCRIPT, TYPESCRIPT);
    private static final Set<Language> JS = Set.of(JAVASCRIPT, TYPESCRIPT);

    static final List<Rule> RULES = List.of(
            // ---- Secrets (raw source: secrets in comments are still leaked) ----
            Rule.raw("CP-SEC-001", ALL,
                    "(?i)\\b(password|passwd|pwd|secret|api[_-]?key|access[_-]?token|auth[_-]?token|client[_-]?secret)\\w*[\"']?\\s*[:=]\\s*[\"'][^\"'\\s]{6,}[\"']",
                    HIGH, SECURITY, "Hard-coded credential",
                    "A credential-like value is assigned from a string literal.",
                    "Load secrets from environment variables or a secret manager and rotate the exposed value."),
            Rule.raw("CP-SEC-002", ALL, "-----BEGIN (?:RSA |EC |DSA |OPENSSH )?PRIVATE KEY-----", CRITICAL, SECURITY,
                    "Embedded private key", "A private key is embedded in source code.",
                    "Remove the key from source control, revoke it, and load keys from a secure store."),
            Rule.raw("CP-SEC-003", ALL, "\\b(AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{36,}|sk-[A-Za-z0-9_-]{20,})\\b",
                    CRITICAL, SECURITY, "Cloud/API access key in source",
                    "A string matching a well-known access-key format was found.",
                    "Revoke the key immediately and move it to a secret store."),
            Rule.of("CP-SEC-004", ALL,
                    "(?i)(\"\\s*(SELECT|INSERT\\s+INTO|UPDATE|DELETE\\s+FROM)\\b[^\"\\n]*\"|'\\s*(SELECT|INSERT\\s+INTO|UPDATE|DELETE\\s+FROM)\\b[^'\\n]*')\\s*\\+",
                    HIGH, SECURITY, "SQL built by string concatenation",
                    "An SQL statement is assembled with string concatenation, which enables SQL injection.",
                    "Use parameterised queries / prepared statements."),
            Rule.of("CP-SEC-005", Set.of(PYTHON), "(?i)\\bf[\"']\\s*(SELECT|INSERT\\s+INTO|UPDATE|DELETE\\s+FROM)\\b[^\"'\\n]*\\{",
                    HIGH, SECURITY, "SQL built with an f-string",
                    "An SQL statement interpolates values with an f-string, which enables SQL injection.",
                    "Pass parameters separately to cursor.execute(sql, params)."),
            Rule.of("CP-SEC-006", JS, "(?i)`\\s*(SELECT|INSERT\\s+INTO|UPDATE|DELETE\\s+FROM)\\b[^`]*\\$\\{",
                    HIGH, SECURITY, "SQL built with a template literal",
                    "An SQL statement interpolates values with a template literal, which enables SQL injection.",
                    "Use your driver's parameter placeholders instead of interpolation."),

            // ---- Maintainability (raw) ----
            Rule.raw("CP-MNT-001", ALL, "(?i)(//|#|/\\*|\\*)\\s*(TODO|FIXME|HACK|XXX)\\b", INFO, MAINTAINABILITY,
                    "Unresolved TODO/FIXME", "The code contains an unresolved TODO/FIXME marker.",
                    "Resolve it or track it in an issue tracker."),

            // ---- Java ----
            Rule.of("CP-JAVA-001", Set.of(JAVA), "catch\\s*\\([^)]*\\)\\s*\\{\\s*}", MEDIUM, ERROR_HANDLING,
                    "Empty catch block", "An exception is caught and silently ignored.",
                    "Handle the exception, log it with context, or rethrow it."),
            Rule.of("CP-JAVA-002", Set.of(JAVA), "catch\\s*\\(\\s*(?:final\\s+)?(Exception|Throwable|RuntimeException)\\s+\\w+\\s*\\)",
                    MEDIUM, ERROR_HANDLING, "Overly broad catch",
                    "Catching Exception/Throwable hides unexpected failures, including programming errors.",
                    "Catch the specific checked exceptions you can handle."),
            Rule.of("CP-JAVA-003", Set.of(JAVA), "(\"[^\"\\n]*\"\\s*[!=]=(?!=))|((?<![!=<>])[!=]=\\s*\"[^\"\\n]*\")", HIGH, BUG,
                    "String compared with == / !=", "== compares object references, not string contents.",
                    "Use \"literal\".equals(value) or Objects.equals(a, b)."),
            Rule.of("CP-JAVA-004", Set.of(JAVA), "\\.printStackTrace\\s*\\(\\s*\\)", LOW, ERROR_HANDLING,
                    "printStackTrace() used", "Stack traces printed to stderr bypass logging configuration.",
                    "Use a logger: log.error(\"context\", ex)."),
            Rule.of("CP-JAVA-005", Set.of(JAVA), "System\\.(out|err)\\.print", LOW, BEST_PRACTICE,
                    "Console output instead of logging", "System.out/err is used for output.",
                    "Use SLF4J or java.util.logging."),
            Rule.of("CP-JAVA-006", Set.of(JAVA),
                    "^(?![ \\t]*try\\s*\\().*=\\s*new\\s+(FileInputStream|FileOutputStream|FileReader|FileWriter|BufferedReader|BufferedWriter|PrintWriter|Socket|ZipFile|RandomAccessFile)\\s*\\(",
                    MEDIUM, RESOURCE_MANAGEMENT, "Resource opened outside try-with-resources",
                    "A closeable resource is created outside try-with-resources and may leak on exceptions.",
                    "Use try (var r = new ...) { ... } so the resource is always closed."),
            Rule.of("CP-JAVA-007", Set.of(JAVA), "^(?![ \\t]*try\\s*\\().*=\\s*\\w*\\.?getConnection\\s*\\(", MEDIUM,
                    RESOURCE_MANAGEMENT, "Connection obtained outside try-with-resources",
                    "A JDBC connection is acquired outside try-with-resources and may leak.",
                    "Acquire connections in try-with-resources or use a managed template."),
            Rule.of("CP-JAVA-008", Set.of(JAVA), "\\.equals\\s*\\(\\s*null\\s*\\)", MEDIUM, NULL_SAFETY,
                    "equals(null) comparison", "x.equals(null) is always false and throws if x is null.",
                    "Use x == null."),

            // ---- Python ----
            Rule.of("CP-PY-001", Set.of(PYTHON), "^\\s*except\\s*:", MEDIUM, ERROR_HANDLING, "Bare except",
                    "A bare except also catches SystemExit and KeyboardInterrupt.",
                    "Catch specific exceptions, e.g. except ValueError:."),
            Rule.of("CP-PY-002", Set.of(PYTHON), "(?<![\\w.])(eval|exec)\\s*\\(", HIGH, SECURITY, "Use of eval/exec",
                    "eval/exec executes arbitrary code and is dangerous with untrusted input.",
                    "Use ast.literal_eval or explicit parsing."),
            Rule.of("CP-PY-003", Set.of(PYTHON), "def\\s+\\w+\\s*\\([^)]*=\\s*(\\[\\s*]|\\{\\s*}|set\\(\\s*\\)|list\\(\\s*\\)|dict\\(\\s*\\))",
                    MEDIUM, BUG, "Mutable default argument",
                    "Default arguments are evaluated once, so mutations leak between calls.",
                    "Default to None and create the object inside the function."),
            Rule.of("CP-PY-004", Set.of(PYTHON), "[!=]=\\s*None\\b", LOW, BEST_PRACTICE, "Comparison to None with ==",
                    "None should be compared by identity.", "Use 'is None' / 'is not None'."),
            Rule.of("CP-PY-005", Set.of(PYTHON), "^(?![ \\t]*with\\b).*=\\s*open\\s*\\(", MEDIUM, RESOURCE_MANAGEMENT,
                    "File opened without a context manager", "The file handle may not be closed if an exception occurs.",
                    "Use 'with open(...) as f:'."),
            Rule.of("CP-PY-006", Set.of(PYTHON), "shell\\s*=\\s*True", HIGH, SECURITY, "subprocess with shell=True",
                    "Running commands through a shell enables command injection.",
                    "Pass an argument list and keep shell=False."),
            Rule.of("CP-PY-007", Set.of(PYTHON), "\\bpickle\\.loads?\\s*\\(|\\byaml\\.load\\s*\\((?![^)]*Loader\\s*=\\s*yaml\\.SafeLoader)",
                    HIGH, SECURITY, "Unsafe deserialisation",
                    "pickle/yaml.load can execute arbitrary code when loading untrusted data.",
                    "Use json, or yaml.safe_load."),
            Rule.of("CP-PY-008", Set.of(PYTHON), "^\\s*from\\s+\\S+\\s+import\\s+\\*", LOW, MAINTAINABILITY, "Wildcard import",
                    "Wildcard imports pollute the namespace and hide dependencies.", "Import names explicitly."),
            Rule.of("CP-PY-009", Set.of(PYTHON), "except[^:\\n]*:\\s*\\n\\s*pass\\b", MEDIUM, ERROR_HANDLING,
                    "Exception silently ignored", "An exception handler only contains 'pass'.",
                    "Log or handle the exception explicitly."),

            // ---- JavaScript / TypeScript ----
            Rule.of("CP-JS-001", JS, "(?<![=!<>])(==|!=)(?!=)", MEDIUM, BUG, "Loose equality",
                    "== and != perform type coercion and can produce surprising results.", "Use === and !==."),
            Rule.of("CP-JS-002", JS, "(?<![\\w.])eval\\s*\\(|new\\s+Function\\s*\\(", HIGH, SECURITY,
                    "Dynamic code evaluation", "eval/new Function execute arbitrary code.",
                    "Avoid dynamic evaluation; use JSON.parse or explicit logic."),
            Rule.of("CP-JS-003", JS, "\\.(innerHTML|outerHTML)\\s*\\+?=|document\\.write\\s*\\(|dangerouslySetInnerHTML",
                    HIGH, SECURITY, "Potential XSS sink", "HTML is written directly into the DOM.",
                    "Use textContent, or sanitise HTML with a vetted library (e.g. DOMPurify)."),
            Rule.of("CP-JS-004", JS, "\\bconsole\\.(log|debug)\\s*\\(", LOW, BEST_PRACTICE, "Console logging left in code",
                    "console.log statements are usually debugging leftovers.", "Remove or use a proper logger."),
            Rule.of("CP-JS-005", JS, "(?<![\\w.])var\\s+\\w", LOW, BEST_PRACTICE, "Use of var",
                    "var is function-scoped and hoisted, which causes subtle bugs.", "Use const or let."),
            Rule.of("CP-JS-006", JS, "catch\\s*(\\([^)]*\\))?\\s*\\{\\s*}", MEDIUM, ERROR_HANDLING, "Empty catch block",
                    "An error is caught and silently ignored.", "Handle, log or rethrow the error."),
            Rule.of("CP-TS-001", Set.of(TYPESCRIPT), ":\\s*any\\b|\\bas\\s+any\\b|<any>", LOW, MAINTAINABILITY,
                    "Use of 'any'", "'any' disables type checking.", "Use a precise type or 'unknown' with narrowing."),
            Rule.of("CP-TS-002", Set.of(TYPESCRIPT), "[\\w)\\]]!\\.\\w", LOW, NULL_SAFETY, "Non-null assertion",
                    "The non-null assertion operator suppresses null checks at compile time.",
                    "Narrow the value with an explicit check or optional chaining.")
    );

    @Override
    public String name() {
        return "codepilot-rules";
    }

    @Override
    public boolean supports(SourceFile file) {
        return file.language() != Language.MIXED;
    }

    @Override
    public List<FindingDraft> analyze(SourceFile file) {
        String raw = file.content();
        String stripped = CommentStripper.strip(raw, file.language());
        int[] lineStarts = lineStarts(raw);
        List<FindingDraft> findings = new ArrayList<>();
        java.util.Set<String> seen = new java.util.HashSet<>();

        for (Rule rule : RULES) {
            if (!rule.languages().contains(file.language())) {
                continue;
            }
            Matcher m = rule.pattern().matcher(rule.matchRaw() ? raw : stripped);
            int count = 0;
            while (m.find() && count < MAX_PER_RULE) {
                int line = lineOf(lineStarts, m.start());
                String key = line + ":" + rule.category() + ":" + rule.title();
                if (!seen.add(key)) {
                    continue;
                }
                findings.add(draft(rule, file.fileName(), line));
                count++;
            }
        }
        findings.addAll(layoutFindings(file, stripped));
        return findings;
    }

    private List<FindingDraft> layoutFindings(SourceFile file, String stripped) {
        List<FindingDraft> out = new ArrayList<>();
        String[] lines = file.content().split("\n", -1);
        String[] code = stripped.split("\n", -1);
        int longLines = 0;
        int deep = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].length() > MAX_LINE_LENGTH && longLines < MAX_PER_RULE) {
                out.add(new FindingDraft(FindingSource.STATIC, "CP-READ-001", "Line too long",
                        "Line is " + lines[i].length() + " characters long (limit " + MAX_LINE_LENGTH + ").",
                        LOW, READABILITY, file.fileName(), i + 1, i + 1, null,
                        "Break the expression into smaller, named parts.", null));
                longLines++;
            }
            String c = i < code.length ? code[i] : "";
            if (!c.isBlank() && indentWidth(c) > MAX_INDENT && deep < MAX_PER_RULE) {
                out.add(new FindingDraft(FindingSource.STATIC, "CP-READ-002", "Deeply nested code",
                        "Indentation depth suggests more than " + (MAX_INDENT / 4) + " levels of nesting.",
                        LOW, MAINTAINABILITY, file.fileName(), i + 1, i + 1, null,
                        "Extract nested blocks into functions or use early returns / guard clauses.", null));
                deep++;
                // skip the rest of this nested block to avoid one finding per line
                while (i + 1 < code.length && (code[i + 1].isBlank() || indentWidth(code[i + 1]) > MAX_INDENT)) {
                    i++;
                }
            }
        }
        return out;
    }

    private static FindingDraft draft(Rule rule, String fileName, int line) {
        return new FindingDraft(FindingSource.STATIC, rule.id(), rule.title(), rule.description(), rule.severity(),
                rule.category(), fileName, line, line, null, rule.recommendation(), null);
    }

    static int indentWidth(String line) {
        int width = 0;
        for (char ch : line.toCharArray()) {
            if (ch == ' ') {
                width++;
            } else if (ch == '\t') {
                width += 4;
            } else {
                break;
            }
        }
        return width;
    }

    static int[] lineStarts(String s) {
        List<Integer> starts = new ArrayList<>();
        starts.add(0);
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == '\n') {
                starts.add(i + 1);
            }
        }
        return starts.stream().mapToInt(Integer::intValue).toArray();
    }

    static int lineOf(int[] lineStarts, int offset) {
        int lo = 0;
        int hi = lineStarts.length - 1;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (lineStarts[mid] <= offset) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo + 1;
    }
}
