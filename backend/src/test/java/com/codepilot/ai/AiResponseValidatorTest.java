package com.codepilot.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.codepilot.ai.model.AiExplanationResult;
import com.codepilot.ai.model.AiFinding;
import com.codepilot.ai.model.AiTestGenerationResult;
import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AiResponseValidatorTest {

    private final AiResponseValidator validator = new AiResponseValidator();

    private static AiFinding finding(String title, String severity, String category, int start, int end) {
        return new AiFinding(title, "desc", severity, category, "", start, end, "why", "fix", "");
    }

    @Test
    void normalisesFindings() {
        List<FindingDraft> out = validator.findings(List.of(finding("Null risk", "major", "null safety", 50, 2)), 10, "A.java");
        assertThat(out).singleElement().satisfies(f -> {
            assertThat(f.source()).isEqualTo(FindingSource.AI);
            assertThat(f.severity()).isEqualTo(Severity.HIGH);
            assertThat(f.category()).isEqualTo(FindingCategory.NULL_SAFETY);
            assertThat(f.lineStart()).isEqualTo(10);
            assertThat(f.lineEnd()).isEqualTo(10);
            assertThat(f.fileName()).isEqualTo("A.java");
            assertThat(f.suggestedCode()).isNull();
        });
    }

    @Test
    void dropsBlankAndNullFindingsAndUnknownLines() {
        List<AiFinding> raw = new ArrayList<>();
        raw.add(null);
        raw.add(finding(" ", "HIGH", "BUG", 1, 1));
        raw.add(finding("Ok", "weird", "nonsense", 0, 0));
        List<FindingDraft> out = validator.findings(raw, 10, null);
        assertThat(out).singleElement().satisfies(f -> {
            assertThat(f.severity()).isEqualTo(Severity.INFO);
            assertThat(f.category()).isEqualTo(FindingCategory.BEST_PRACTICE);
            assertThat(f.lineStart()).isNull();
        });
    }

    @Test
    void capsNumberOfFindings() {
        List<AiFinding> raw = new ArrayList<>();
        for (int i = 0; i < 80; i++) {
            raw.add(finding("F" + i, "LOW", "READABILITY", 1, 1));
        }
        assertThat(validator.findings(raw, 5, null)).hasSize(AiResponseValidator.MAX_FINDINGS);
    }

    @Test
    void multiFileFindingsUseEachFilesLineCount() {
        AiFinding f = new AiFinding("t", "d", "LOW", "BUG", "src/a.py", 99, 99, "", "", "");
        List<FindingDraft> out = validator.findingsForFiles(List.of(f), Map.of("src/a.py", 20));
        assertThat(out.get(0).lineStart()).isEqualTo(20);
        assertThat(out.get(0).fileName()).isEqualTo("src/a.py");
    }

    @Test
    void requireTextRejectsMissingFields() {
        assertThatThrownBy(() -> validator.requireText("  ", "summary"))
                .isInstanceOf(AiProviderException.class)
                .extracting(e -> ((AiProviderException) e).getKind())
                .isEqualTo(AiProviderException.Kind.INVALID_RESPONSE);
    }

    @Test
    void explanationRequiresOverviewAndClampsLines() {
        AiExplanationResult raw = new AiExplanationResult("Does things",
                List.of(new AiExplanationResult.LineExplanation(0, 99, "all lines")),
                List.of(new AiExplanationResult.FunctionExplanation("main", "main()", "entry", "", "", 3)),
                null, List.of("step"), null);
        AiExplanationResult out = validator.explanation(raw, 5);
        assertThat(out.lineByLine().get(0).lineStart()).isEqualTo(1);
        assertThat(out.lineByLine().get(0).lineEnd()).isEqualTo(5);
        assertThat(out.algorithm()).isNotNull();
        assertThat(out.dependencies()).isEmpty();

        AiExplanationResult missing = new AiExplanationResult("", List.of(), List.of(), null, List.of(), List.of());
        assertThatThrownBy(() -> validator.explanation(missing, 5)).isInstanceOf(AiProviderException.class);
    }

    @Test
    void testsRequireAtLeastOneUsableCaseAndNormaliseTypes() {
        AiTestGenerationResult raw = new AiTestGenerationResult("JUnit 5", "", List.of(
                new AiTestGenerationResult.AiTestCase("addsNumbers", "edge", "d", "@Test void t() {}", "e"),
                new AiTestGenerationResult.AiTestCase("", "NORMAL", "d", "code", "e")), "file");
        AiTestGenerationResult out = validator.tests(raw);
        assertThat(out.tests()).singleElement().extracting(AiTestGenerationResult.AiTestCase::type).isEqualTo("EDGE_CASE");

        AiTestGenerationResult empty = new AiTestGenerationResult("x", "", List.of(), "");
        assertThatThrownBy(() -> validator.tests(empty)).isInstanceOf(AiProviderException.class);
    }
}
