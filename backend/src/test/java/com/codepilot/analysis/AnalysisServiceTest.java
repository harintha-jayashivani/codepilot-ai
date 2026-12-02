package com.codepilot.analysis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.codepilot.ai.AiProviderException;
import com.codepilot.ai.AiResponse;
import com.codepilot.ai.AiResponseValidator;
import com.codepilot.ai.AiService;
import com.codepilot.ai.PromptBuilder;
import com.codepilot.ai.model.AiBugDetectionResult;
import com.codepilot.ai.model.AiFinding;
import com.codepilot.ai.model.AiReviewResult;
import com.codepilot.ai.model.AiStaticAssessment;
import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.CodeSubmissionRequest;
import com.codepilot.analysis.dto.ExplanationRequest;
import com.codepilot.analysis.dto.TestGenerationRequest;
import com.codepilot.analysis.staticanalysis.BuiltInRuleAnalyzer;
import com.codepilot.analysis.staticanalysis.StaticAnalysisService;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import com.codepilot.config.AnalysisProperties;
import com.codepilot.exception.ApiException;
import com.codepilot.user.UserService;
import com.codepilot.user.UserSettings;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

class AnalysisServiceTest {

    private static final String CODE = "class A {\n  void f(String s) {\n    if (s == \"x\") { System.out.println(s); }\n  }\n}\n";

    private CodeAnalysisRepository repository;
    private AiService ai;
    private ActivityService activity;
    private AnalysisService service;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        repository = mock(CodeAnalysisRepository.class);
        ai = mock(AiService.class);
        activity = mock(ActivityService.class);
        UserService users = mock(UserService.class);
        TransactionTemplate tx = mock(TransactionTemplate.class);
        when(tx.execute(any())).thenAnswer(inv -> ((TransactionCallback<Object>) inv.getArgument(0)).doInTransaction(null));
        when(repository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));
        when(ai.prompts()).thenReturn(new PromptBuilder());
        when(users.getSettings(any())).thenReturn(new UserSettings(1L));

        AnalysisProperties props = new AnalysisProperties(60000, 30, false, false, false, "p/default");
        service = new AnalysisService(repository, new StaticAnalysisService(List.of(new BuiltInRuleAnalyzer())), ai,
                new AiResponseValidator(), new QualityScoreCalculator(), new SecretRedactor(),
                new SourceCodePolicy(props), new AnalysisMapper(new ObjectMapper()), activity, users, tx);
    }

    private static CodeSubmissionRequest request() {
        return new CodeSubmissionRequest(Language.JAVA, CODE, "A.java", null);
    }

    @Test
    void reviewMergesStaticAndAiFindings() {
        AiReviewResult review = new AiReviewResult("Looks mostly fine.", List.of("Small class"), List.of(
                new AiFinding("Method name unclear", "f is not descriptive", "LOW", "READABILITY", "", 2, 2,
                        "Hard to read", "Rename", "void format(String s)")));
        when(ai.generate(eq("review"), anyMap(), eq(AiReviewResult.class)))
                .thenReturn(new AiResponse<>(review, "stub", "stub-model", 100, 50));

        AnalysisDetailResponse result = service.review(1L, request());

        assertThat(result.status()).isEqualTo(AnalysisStatus.COMPLETED);
        assertThat(result.summary()).isEqualTo("Looks mostly fine.");
        assertThat(result.findings()).extracting(f -> f.source()).contains(FindingSource.STATIC, FindingSource.AI);
        assertThat(result.qualityScore()).isLessThan(100);
        assertThat(result.inputTokens()).isEqualTo(100);
        assertThat(result.title()).isEqualTo("A.java");
        verify(activity).record(eq(1L), any(), eq(AnalysisHistory.EventType.CREATED), any(), any());
    }

    @Test
    void reviewDegradesToPartialWhenAiFails() {
        when(ai.generate(eq("review"), anyMap(), eq(AiReviewResult.class)))
                .thenThrow(new AiProviderException(AiProviderException.Kind.RATE_LIMITED, "rate limited"));

        AnalysisDetailResponse result = service.review(1L, request());

        assertThat(result.status()).isEqualTo(AnalysisStatus.PARTIAL);
        assertThat(result.errorMessage()).isEqualTo("rate limited");
        assertThat(result.findings()).isNotEmpty().allMatch(f -> f.source() == FindingSource.STATIC);
        assertThat(result.summary()).contains("AI analysis was unavailable");
    }

    @Test
    void bugDetectionAttachesAiAssessmentsToStaticFindings() {
        AiBugDetectionResult bugs = new AiBugDetectionResult("Risky comparison.",
                List.of(new AiStaticAssessment(1, "likely_real", "Reference comparison"),
                        new AiStaticAssessment(99, "LIKELY_REAL", "out of range is ignored")),
                List.of());
        when(ai.generate(eq("bug-detection"), anyMap(), eq(AiBugDetectionResult.class)))
                .thenReturn(new AiResponse<>(bugs, "stub", "m", 1, 1));

        AnalysisDetailResponse result = service.detectBugs(1L, request());

        assertThat(result.findings().get(0).explanation()).startsWith("AI assessment: LIKELY_REAL");
    }

    @Test
    void explanationPropagatesAiErrors() {
        when(ai.generate(eq("explanation"), anyMap(), any()))
                .thenThrow(new AiProviderException(AiProviderException.Kind.NOT_CONFIGURED, "not configured"));
        ExplanationRequest req = new ExplanationRequest(Language.JAVA, CODE, null, null, null);
        assertThatThrownBy(() -> service.explain(1L, req)).isInstanceOf(AiProviderException.class);
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsFrameworkThatDoesNotMatchLanguage() {
        TestGenerationRequest req = new TestGenerationRequest(Language.PYTHON, "def f(): pass", null, null,
                TestGenerationRequest.TestFramework.JEST);
        assertThatThrownBy(() -> service.generateTests(1L, req)).isInstanceOf(ApiException.class)
                .hasMessageContaining("not supported");
    }

    @Test
    void rejectsMismatchedFileExtension() {
        CodeSubmissionRequest req = new CodeSubmissionRequest(Language.JAVA, CODE, "a.py", null);
        assertThatThrownBy(() -> service.review(1L, req)).isInstanceOf(ApiException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void storesRedactedSourceOnly() {
        when(ai.generate(eq("review"), anyMap(), eq(AiReviewResult.class)))
                .thenThrow(new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "down"));
        CodeSubmissionRequest req = new CodeSubmissionRequest(Language.JAVA,
                "class A { String apiKey = \"supersecretvalue\"; }", null, null);
        AnalysisDetailResponse result = service.review(1L, req);
        assertThat(result.sourceCode()).doesNotContain("supersecretvalue").contains("[REDACTED]");
    }
}
