package com.codepilot.analysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class QualityScoreCalculatorTest {

    private final QualityScoreCalculator calculator = new QualityScoreCalculator();

    private static FindingDraft finding(FindingSource source, Severity severity) {
        return new FindingDraft(source, null, "t", "d", severity, FindingCategory.BUG, null, 1, 1, null, null, null);
    }

    @Test
    void perfectScoreWithoutFindings() {
        assertThat(calculator.score(List.of(), 50)).isEqualTo(100);
    }

    @Test
    void appliesSeverityWeights() {
        List<FindingDraft> findings = List.of(finding(FindingSource.STATIC, Severity.CRITICAL),
                finding(FindingSource.STATIC, Severity.HIGH), finding(FindingSource.STATIC, Severity.MEDIUM),
                finding(FindingSource.STATIC, Severity.LOW), finding(FindingSource.STATIC, Severity.INFO));
        assertThat(calculator.score(findings, 80)).isEqualTo(100 - 20 - 10 - 4 - 1);
    }

    @Test
    void normalisesBySizeAbove100Lines() {
        List<FindingDraft> findings = List.of(finding(FindingSource.STATIC, Severity.HIGH));
        assertThat(calculator.score(findings, 500)).isEqualTo(98);
    }

    @Test
    void ignoresAiFindingsForReproducibility() {
        assertThat(calculator.score(List.of(finding(FindingSource.AI, Severity.CRITICAL)), 10)).isEqualTo(100);
    }

    @Test
    void neverBelowZero() {
        List<FindingDraft> many = Collections.nCopies(20, finding(FindingSource.STATIC, Severity.CRITICAL));
        assertThat(calculator.score(many, 10)).isZero();
    }
}
