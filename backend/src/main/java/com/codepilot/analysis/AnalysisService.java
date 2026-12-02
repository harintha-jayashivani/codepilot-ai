package com.codepilot.analysis;

import com.codepilot.ai.AiProviderException;
import com.codepilot.ai.AiResponse;
import com.codepilot.ai.AiResponseValidator;
import com.codepilot.ai.AiService;
import com.codepilot.ai.model.AiAnswer;
import com.codepilot.ai.model.AiBugDetectionResult;
import com.codepilot.ai.model.AiExplanationResult;
import com.codepilot.ai.model.AiReviewResult;
import com.codepilot.ai.model.AiStaticAssessment;
import com.codepilot.ai.model.AiTestGenerationResult;
import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.CodeSubmissionRequest;
import com.codepilot.analysis.dto.ExplanationRequest;
import com.codepilot.analysis.dto.FollowUpRequest;
import com.codepilot.analysis.dto.TestGenerationRequest;
import com.codepilot.analysis.dto.TestGenerationRequest.TestFramework;
import com.codepilot.analysis.staticanalysis.SourceFile;
import com.codepilot.analysis.staticanalysis.StaticAnalysisService;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import com.codepilot.exception.ApiException;
import com.codepilot.user.UserService;
import com.codepilot.user.UserSettings;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Orchestrates the code-level features: review, bug detection, explanation, test generation and
 * follow-up questions. AI calls are made outside database transactions; results are persisted
 * atomically afterwards.
 */
@Service
public class AnalysisService {

    private static final int FOLLOW_UP_HISTORY = 10;

    private final CodeAnalysisRepository repository;
    private final StaticAnalysisService staticAnalysis;
    private final AiService ai;
    private final AiResponseValidator validator;
    private final QualityScoreCalculator scoreCalculator;
    private final SecretRedactor redactor;
    private final SourceCodePolicy policy;
    private final AnalysisMapper mapper;
    private final ActivityService activity;
    private final UserService userService;
    private final TransactionTemplate tx;

    public AnalysisService(CodeAnalysisRepository repository, StaticAnalysisService staticAnalysis, AiService ai,
                           AiResponseValidator validator, QualityScoreCalculator scoreCalculator,
                           SecretRedactor redactor, SourceCodePolicy policy, AnalysisMapper mapper,
                           ActivityService activity, UserService userService, TransactionTemplate tx) {
        this.repository = repository;
        this.staticAnalysis = staticAnalysis;
        this.ai = ai;
        this.validator = validator;
        this.scoreCalculator = scoreCalculator;
        this.redactor = redactor;
        this.policy = policy;
        this.mapper = mapper;
        this.activity = activity;
        this.userService = userService;
        this.tx = tx;
    }

    /** Validated, normalised input shared by every feature. */
    record Prepared(Language language, String code, String redacted, String fileName, String title, int lineCount,
                    String hash) {
        String label() {
            return fileName != null ? fileName : "snippet";
        }
    }

    // ------------------------------------------------------------------ Review

    public AnalysisDetailResponse review(Long userId, CodeSubmissionRequest request) {
        long start = System.nanoTime();
        Prepared p = prepare(request.language(), request.code(), request.fileName(), request.title());
        StaticAnalysisService.Result st = staticAnalysis.analyze(new SourceFile(p.label(), p.language(), p.code()));
        List<FindingDraft> findings = new ArrayList<>(st.findings());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("staticTools", st.toolsUsed());

        String summary;
        String error = null;
        AiResponse<?> usage = null;
        try {
            AiResponse<AiReviewResult> response = ai.generate("review", Map.of(
                    "language", p.language().displayName(),
                    "staticFindings", formatStaticFindings(st.findings()),
                    "code", ai.prompts().untrustedCode("source_code", p.redacted())), AiReviewResult.class);
            summary = validator.requireText(response.value().summary(), "summary");
            result.put("strengths", validator.stringList(response.value().strengths(), 10));
            findings.addAll(validator.findings(response.value().findings(), p.lineCount(), p.fileName()));
            usage = response;
        } catch (AiProviderException ex) {
            error = ex.getMessage();
            summary = staticOnlySummary(st.findings());
        }
        int score = scoreCalculator.score(st.findings(), p.lineCount());
        return save(userId, AnalysisType.REVIEW, p, summary, score, result, findings, List.of(), usage, error, start);
    }

    // ------------------------------------------------------------------ Bug detection

    public AnalysisDetailResponse detectBugs(Long userId, CodeSubmissionRequest request) {
        long start = System.nanoTime();
        Prepared p = prepare(request.language(), request.code(), request.fileName(), request.title());
        StaticAnalysisService.Result st = staticAnalysis.analyze(new SourceFile(p.label(), p.language(), p.code()));
        List<FindingDraft> staticFindings = new ArrayList<>(st.findings());
        List<FindingDraft> aiFindings = new ArrayList<>();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("staticTools", st.toolsUsed());

        String summary;
        String error = null;
        AiResponse<?> usage = null;
        try {
            AiResponse<AiBugDetectionResult> response = ai.generate("bug-detection", Map.of(
                    "language", p.language().displayName(),
                    "staticFindings", formatStaticFindings(staticFindings),
                    "code", ai.prompts().untrustedCode("source_code", p.redacted())), AiBugDetectionResult.class);
            summary = validator.requireText(response.value().summary(), "summary");
            applyAssessments(staticFindings, response.value().staticAssessments());
            aiFindings.addAll(validator.findings(response.value().findings(), p.lineCount(), p.fileName()));
            usage = response;
        } catch (AiProviderException ex) {
            error = ex.getMessage();
            summary = staticOnlySummary(st.findings());
        }
        List<FindingDraft> all = new ArrayList<>(staticFindings);
        all.addAll(aiFindings);
        int score = scoreCalculator.score(st.findings(), p.lineCount());
        return save(userId, AnalysisType.BUG_DETECTION, p, summary, score, result, all, List.of(), usage, error, start);
    }

    // ------------------------------------------------------------------ Explanation

    public AnalysisDetailResponse explain(Long userId, ExplanationRequest request) {
        long start = System.nanoTime();
        Prepared p = prepare(request.language(), request.code(), request.fileName(), request.title());
        ExplanationRequest.Depth depth = request.depth() == null ? ExplanationRequest.Depth.INTERMEDIATE : request.depth();
        AiResponse<AiExplanationResult> response = ai.generate("explanation", Map.of(
                "language", p.language().displayName(),
                "depth", depth.name().toLowerCase(),
                "code", ai.prompts().untrustedCode("source_code", p.redacted())), AiExplanationResult.class);
        AiExplanationResult explanation = validator.explanation(response.value(), p.lineCount());
        String summary = truncate(explanation.overview(), 600);
        return save(userId, AnalysisType.EXPLANATION, p, summary, null, explanation, List.of(), List.of(), response,
                null, start);
    }

    // ------------------------------------------------------------------ Test generation

    public AnalysisDetailResponse generateTests(Long userId, TestGenerationRequest request) {
        long start = System.nanoTime();
        Prepared p = prepare(request.language(), request.code(), request.fileName(), request.title());
        TestFramework framework = resolveFramework(userId, p.language(), request.framework());
        AiResponse<AiTestGenerationResult> response = ai.generate("test-generation", Map.of(
                "language", p.language().displayName(),
                "framework", frameworkLabel(framework),
                "mocking", mockingLabel(framework),
                "code", ai.prompts().untrustedCode("source_code", p.redacted())), AiTestGenerationResult.class);
        AiTestGenerationResult tests = validator.tests(response.value());

        List<GeneratedTest> generated = new ArrayList<>();
        for (int i = 0; i < tests.tests().size(); i++) {
            AiTestGenerationResult.AiTestCase t = tests.tests().get(i);
            generated.add(new GeneratedTest(framework.name(), t.name(), t.type(), t.description(), t.code(),
                    t.explanation(), i));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("framework", framework.name());
        result.put("setupNotes", tests.setupNotes());
        result.put("completeTestFile", tests.completeTestFile());
        String summary = "Generated " + generated.size() + " " + frameworkLabel(framework) + " test cases ("
                + countByType(generated) + ").";
        return save(userId, AnalysisType.TEST_GENERATION, p, summary, null, result, List.of(), generated, response,
                null, start);
    }

    // ------------------------------------------------------------------ Follow-up questions

    public AnalysisDetailResponse followUp(Long userId, Long analysisId, FollowUpRequest request) {
        record Context(Language language, String code, String history, AnalysisType type) { }
        Context ctx = tx.execute(status -> {
            CodeAnalysis a = repository.findByIdAndUserId(analysisId, userId)
                    .orElseThrow(() -> ApiException.notFound("Analysis"));
            if (a.getSourceCode() == null || a.getAnalysisType() == AnalysisType.REPOSITORY) {
                throw ApiException.badRequest("Follow-up questions require the stored source code of a code analysis");
            }
            List<AnalysisMessage> messages = a.getMessages();
            StringBuilder history = new StringBuilder();
            if (a.getSummary() != null) {
                history.append("Initial analysis summary: ").append(a.getSummary()).append('\n');
            }
            messages.stream().skip(Math.max(0, messages.size() - FOLLOW_UP_HISTORY)).forEach(m ->
                    history.append(m.getRole() == AnalysisMessage.Role.USER ? "Developer: " : "CodePilot: ")
                            .append(m.getContent()).append('\n'));
            return new Context(a.getLanguage(), a.getSourceCode(), history.toString(), a.getAnalysisType());
        });

        String question = request.question().trim();
        AiResponse<AiAnswer> response = ai.generate("follow-up", Map.of(
                "language", ctx.language().displayName(),
                "history", ai.prompts().untrusted("conversation", ctx.history().isBlank() ? "(none)" : ctx.history()),
                "code", ai.prompts().untrustedCode("source_code", ctx.code()),
                "question", ai.prompts().untrusted("question", question)), AiAnswer.class);
        String answer = validator.requireText(response.value().answer(), "answer");

        return tx.execute(status -> {
            CodeAnalysis a = repository.findByIdAndUserId(analysisId, userId)
                    .orElseThrow(() -> ApiException.notFound("Analysis"));
            a.addMessage(new AnalysisMessage(AnalysisMessage.Role.USER, question));
            a.addMessage(new AnalysisMessage(AnalysisMessage.Role.ASSISTANT, answer));
            a.setAiUsage(response.provider(), response.model(), response.inputTokens(), response.outputTokens());
            repository.saveAndFlush(a);
            activity.record(userId, a.getId(), AnalysisHistory.EventType.FOLLOW_UP, ctx.type(),
                    "Asked a follow-up question about \"" + a.getTitle() + "\"");
            return mapper.toDetail(a);
        });
    }

    // ------------------------------------------------------------------ helpers

    Prepared prepare(Language language, String rawCode, String rawFileName, String rawTitle) {
        if (language == Language.MIXED) {
            throw ApiException.badRequest("Select a specific language");
        }
        String code = policy.normalize(rawCode);
        String fileName = policy.validateFileName(rawFileName, language);
        String title = rawTitle != null && !rawTitle.isBlank() ? rawTitle.trim()
                : fileName != null ? fileName : language.displayName() + " snippet";
        int lines = code.split("\n", -1).length;
        return new Prepared(language, code, redactor.redact(code), fileName, title, lines, sha256(code));
    }

    private AnalysisDetailResponse save(Long userId, AnalysisType type, Prepared p, String summary, Integer score,
                                        Object result, List<FindingDraft> findings, List<GeneratedTest> tests,
                                        AiResponse<?> usage, String error, long startNanos) {
        boolean storeSource = userService.getSettings(userId).isStoreSourceCode();
        return tx.execute(status -> {
            CodeAnalysis analysis = new CodeAnalysis(userId, type, p.language(), truncate(p.title(), 255));
            analysis.setFileName(p.fileName());
            analysis.setSourceCode(storeSource ? p.redacted() : null);
            analysis.setSourceHash(p.hash());
            analysis.setLineCount(p.lineCount());
            analysis.setStatus(error == null ? AnalysisStatus.COMPLETED : AnalysisStatus.PARTIAL);
            analysis.setSummary(summary);
            analysis.setQualityScore(score);
            analysis.setResultJson(result == null ? null : mapper.writeJson(result));
            analysis.setErrorMessage(error == null ? null : truncate(error, 1000));
            if (usage != null) {
                analysis.setAiUsage(usage.provider(), usage.model(), usage.inputTokens(), usage.outputTokens());
            }
            findings.forEach(f -> analysis.addFinding(AnalysisFinding.from(f)));
            tests.forEach(analysis::addTest);
            analysis.setDurationMs((System.nanoTime() - startNanos) / 1_000_000);
            repository.saveAndFlush(analysis);
            activity.record(userId, analysis.getId(), AnalysisHistory.EventType.CREATED, type,
                    describe(type) + " \"" + analysis.getTitle() + "\"");
            return mapper.toDetail(analysis);
        });
    }

    private void applyAssessments(List<FindingDraft> staticFindings, List<AiStaticAssessment> assessments) {
        if (assessments == null) {
            return;
        }
        for (AiStaticAssessment a : assessments) {
            if (a == null) {
                continue;
            }
            int index = a.staticFindingId() - 1;
            if (index < 0 || index >= staticFindings.size()) {
                continue;
            }
            String verdict = a.verdict() == null ? "NEEDS_CONTEXT" : a.verdict().trim().toUpperCase();
            if (!List.of("LIKELY_REAL", "LIKELY_FALSE_POSITIVE", "NEEDS_CONTEXT").contains(verdict)) {
                verdict = "NEEDS_CONTEXT";
            }
            String note = a.note() == null ? "" : truncate(a.note().trim(), 1000);
            staticFindings.set(index, staticFindings.get(index)
                    .withExplanation("AI assessment: " + verdict + (note.isEmpty() ? "" : " — " + note)));
        }
    }

    static String formatStaticFindings(List<FindingDraft> findings) {
        if (findings.isEmpty()) {
            return "(none)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < findings.size(); i++) {
            FindingDraft f = findings.get(i);
            sb.append('#').append(i + 1).append(" [").append(f.severity()).append("] ")
                    .append(f.ruleId() == null ? "" : f.ruleId() + " ")
                    .append("line ").append(f.lineStart() == null ? "?" : f.lineStart()).append(": ")
                    .append(f.title()).append(" — ").append(f.description()).append('\n');
        }
        return sb.toString();
    }

    static String staticOnlySummary(List<FindingDraft> findings) {
        if (findings.isEmpty()) {
            return "Static analysis found no issues. AI analysis was unavailable.";
        }
        Map<Severity, Long> counts = new EnumMap<>(Severity.class);
        findings.forEach(f -> counts.merge(f.severity(), 1L, Long::sum));
        StringBuilder sb = new StringBuilder("Static analysis found ").append(findings.size()).append(" issue(s) (");
        counts.forEach((s, c) -> sb.append(c).append(' ').append(s.name().toLowerCase()).append(", "));
        sb.setLength(sb.length() - 2);
        return sb.append("). AI analysis was unavailable.").toString();
    }

    private TestFramework resolveFramework(Long userId, Language language, TestFramework requested) {
        return switch (language) {
            case JAVA -> requireFramework(requested, TestFramework.JUNIT5, List.of(TestFramework.JUNIT5));
            case PYTHON -> requireFramework(requested, TestFramework.PYTEST, List.of(TestFramework.PYTEST));
            case JAVASCRIPT, TYPESCRIPT -> {
                TestFramework fallback = userService.getSettings(userId).getTestFrameworkJs()
                        == UserSettings.JsTestFramework.JEST ? TestFramework.JEST : TestFramework.VITEST;
                yield requireFramework(requested, fallback, List.of(TestFramework.JEST, TestFramework.VITEST));
            }
            case MIXED -> throw ApiException.badRequest("Select a specific language");
        };
    }

    private static TestFramework requireFramework(TestFramework requested, TestFramework fallback,
                                                  List<TestFramework> allowed) {
        if (requested == null) {
            return fallback;
        }
        if (!allowed.contains(requested)) {
            throw ApiException.badRequest("Framework " + requested + " is not supported for this language");
        }
        return requested;
    }

    private static String frameworkLabel(TestFramework f) {
        return switch (f) {
            case JUNIT5 -> "JUnit 5";
            case PYTEST -> "pytest";
            case JEST -> "Jest";
            case VITEST -> "Vitest";
        };
    }

    private static String mockingLabel(TestFramework f) {
        return switch (f) {
            case JUNIT5 -> "Mockito";
            case PYTEST -> "unittest.mock / pytest monkeypatch";
            case JEST -> "jest.fn / jest.mock";
            case VITEST -> "vi.fn / vi.mock";
        };
    }

    private static String countByType(List<GeneratedTest> tests) {
        Map<String, Long> counts = new LinkedHashMap<>();
        tests.forEach(t -> counts.merge(t.getTestType().toLowerCase().replace('_', ' '), 1L, Long::sum));
        StringBuilder sb = new StringBuilder();
        counts.forEach((k, v) -> sb.append(v).append(' ').append(k).append(", "));
        return sb.length() > 2 ? sb.substring(0, sb.length() - 2) : "";
    }

    private static String describe(AnalysisType type) {
        return switch (type) {
            case REVIEW -> "Reviewed";
            case BUG_DETECTION -> "Scanned for bugs";
            case EXPLANATION -> "Explained";
            case TEST_GENERATION -> "Generated tests for";
            case REPOSITORY -> "Analysed repository";
        };
    }

    static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    static String truncate(String s, int max) {
        return s == null || s.length() <= max ? s : s.substring(0, max);
    }
}
