package com.codepilot.ai;

import com.codepilot.ai.model.AiExplanationResult;
import com.codepilot.ai.model.AiFinding;
import com.codepilot.ai.model.AiTestGenerationResult;
import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Validates and normalises model output before it is persisted or displayed. The model is
 * treated as an untrusted producer: fields are length-limited, enums are coerced, line numbers
 * are clamped to the real source, and empty/garbage entries are dropped.
 */
@Component
public class AiResponseValidator {

    static final int MAX_FINDINGS = 50;
    static final int MAX_TESTS = 40;
    private static final int MAX_TITLE = 255;
    private static final int MAX_TEXT = 8_000;
    private static final int MAX_CODE = 20_000;
    private static final Set<String> TEST_TYPES = Set.of("NORMAL", "EDGE_CASE", "BOUNDARY", "INVALID_INPUT", "EXCEPTION");

    public String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new AiProviderException(AiProviderException.Kind.INVALID_RESPONSE,
                    "AI response is missing required field '" + field + "'");
        }
        return limit(value.trim(), MAX_TEXT);
    }

    public List<FindingDraft> findings(List<AiFinding> raw, int lineCount, String defaultFileName) {
        if (raw == null) {
            return List.of();
        }
        List<FindingDraft> result = new ArrayList<>();
        for (AiFinding f : raw) {
            if (f == null || isBlank(f.title()) || isBlank(f.description())) {
                continue;
            }
            Integer start = clampLine(f.lineStart(), lineCount);
            Integer end = clampLine(f.lineEnd(), lineCount);
            if (start != null && (end == null || end < start)) {
                end = start;
            }
            if (start == null) {
                end = null;
            }
            String fileName = isBlank(f.fileName()) ? defaultFileName : limit(f.fileName().trim(), 500);
            result.add(new FindingDraft(
                    FindingSource.AI,
                    null,
                    limit(f.title().trim(), MAX_TITLE),
                    limit(f.description().trim(), MAX_TEXT),
                    Severity.parseLenient(f.severity()),
                    FindingCategory.parseLenient(f.category()),
                    fileName,
                    start,
                    end,
                    blankToNull(limit(f.explanation(), MAX_TEXT)),
                    blankToNull(limit(f.recommendation(), MAX_TEXT)),
                    blankToNull(limit(f.suggestedCode(), MAX_CODE))));
            if (result.size() >= MAX_FINDINGS) {
                break;
            }
        }
        return result;
    }

    /** Validates line-scoped findings for multi-file input where each file has its own line count. */
    public List<FindingDraft> findingsForFiles(List<AiFinding> raw, java.util.Map<String, Integer> lineCounts) {
        if (raw == null) {
            return List.of();
        }
        List<FindingDraft> out = new ArrayList<>();
        for (AiFinding f : raw) {
            if (f == null) {
                continue;
            }
            Integer lines = f.fileName() == null ? null : lineCounts.get(f.fileName().trim());
            List<FindingDraft> one = findings(List.of(f), lines == null ? 0 : lines, null);
            out.addAll(one);
            if (out.size() >= MAX_FINDINGS) {
                break;
            }
        }
        return out;
    }

    public AiExplanationResult explanation(AiExplanationResult raw, int lineCount) {
        if (raw == null) {
            throw invalid("empty explanation");
        }
        requireText(raw.overview(), "overview");
        List<AiExplanationResult.LineExplanation> lines = nonNull(raw.lineByLine()).stream()
                .filter(Objects::nonNull)
                .filter(l -> !isBlank(l.explanation()))
                .map(l -> {
                    int start = Math.max(1, Math.min(l.lineStart(), lineCount));
                    int end = Math.max(start, Math.min(l.lineEnd(), lineCount));
                    return new AiExplanationResult.LineExplanation(start, end, limit(l.explanation(), MAX_TEXT));
                })
                .limit(200)
                .toList();
        List<AiExplanationResult.FunctionExplanation> functions = nonNull(raw.functions()).stream()
                .filter(Objects::nonNull)
                .filter(fn -> !isBlank(fn.name()))
                .map(fn -> new AiExplanationResult.FunctionExplanation(limit(fn.name(), MAX_TITLE),
                        limit(nullToEmpty(fn.signature()), 1000), limit(nullToEmpty(fn.purpose()), MAX_TEXT),
                        limit(nullToEmpty(fn.parameters()), MAX_TEXT), limit(nullToEmpty(fn.returns()), MAX_TEXT),
                        Math.max(0, Math.min(fn.lineStart(), lineCount))))
                .limit(100)
                .toList();
        AiExplanationResult.AlgorithmExplanation algorithm = raw.algorithm() == null
                ? new AiExplanationResult.AlgorithmExplanation("", "", "", "")
                : new AiExplanationResult.AlgorithmExplanation(limit(nullToEmpty(raw.algorithm().name()), MAX_TITLE),
                        limit(nullToEmpty(raw.algorithm().description()), MAX_TEXT),
                        limit(nullToEmpty(raw.algorithm().timeComplexity()), 100),
                        limit(nullToEmpty(raw.algorithm().spaceComplexity()), 100));
        List<String> flow = nonNull(raw.executionFlow()).stream().filter(s -> !isBlank(s))
                .map(s -> limit(s, MAX_TEXT)).limit(50).toList();
        List<AiExplanationResult.DependencyExplanation> deps = nonNull(raw.dependencies()).stream()
                .filter(Objects::nonNull).filter(d -> !isBlank(d.name()))
                .map(d -> new AiExplanationResult.DependencyExplanation(limit(d.name(), MAX_TITLE),
                        limit(nullToEmpty(d.purpose()), MAX_TEXT)))
                .limit(50).toList();
        return new AiExplanationResult(limit(raw.overview().trim(), MAX_TEXT), lines, functions, algorithm, flow, deps);
    }

    public AiTestGenerationResult tests(AiTestGenerationResult raw) {
        if (raw == null) {
            throw invalid("empty test generation result");
        }
        List<AiTestGenerationResult.AiTestCase> tests = nonNull(raw.tests()).stream()
                .filter(Objects::nonNull)
                .filter(t -> !isBlank(t.name()) && !isBlank(t.code()))
                .map(t -> new AiTestGenerationResult.AiTestCase(limit(t.name().trim(), MAX_TITLE),
                        normalizeTestType(t.type()), limit(nullToEmpty(t.description()), MAX_TEXT),
                        limit(t.code(), MAX_CODE), limit(nullToEmpty(t.explanation()), MAX_TEXT)))
                .limit(MAX_TESTS)
                .toList();
        if (tests.isEmpty()) {
            throw invalid("no usable test cases were generated");
        }
        return new AiTestGenerationResult(limit(nullToEmpty(raw.framework()), 50),
                limit(nullToEmpty(raw.setupNotes()), MAX_TEXT), tests,
                limit(nullToEmpty(raw.completeTestFile()), 100_000));
    }

    public List<String> stringList(List<String> raw, int max) {
        return nonNull(raw).stream().filter(s -> !isBlank(s)).map(s -> limit(s.trim(), 1000)).limit(max).toList();
    }

    static String normalizeTestType(String type) {
        if (type == null) {
            return "NORMAL";
        }
        String t = type.trim().toUpperCase(Locale.ROOT).replace(' ', '_').replace('-', '_');
        if (t.equals("EDGE")) {
            t = "EDGE_CASE";
        }
        return TEST_TYPES.contains(t) ? t : "NORMAL";
    }

    private static Integer clampLine(int line, int lineCount) {
        if (line <= 0 || lineCount <= 0) {
            return null;
        }
        return Math.min(line, lineCount);
    }

    private static AiProviderException invalid(String reason) {
        return new AiProviderException(AiProviderException.Kind.INVALID_RESPONSE, "Invalid AI response: " + reason);
    }

    private static <T> List<T> nonNull(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private static String nullToEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String blankToNull(String s) {
        return isBlank(s) ? null : s;
    }

    static String limit(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }
}
