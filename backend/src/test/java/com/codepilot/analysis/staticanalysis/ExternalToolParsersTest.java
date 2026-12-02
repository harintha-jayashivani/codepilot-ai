package com.codepilot.analysis.staticanalysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.Severity;
import com.codepilot.config.AnalysisProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.Test;

class ExternalToolParsersTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final AnalysisProperties props = new AnalysisProperties(60000, 30, true, true, true, "p/default");
    private final ExternalToolRunner runner = new ExternalToolRunner();

    @Test
    void parsesRuffJson() {
        String json = """
                [{"code":"F841","message":"Local variable `x` is assigned to but never used",
                  "location":{"row":3,"column":5},"end_location":{"row":3,"column":6},
                  "url":"https://docs.astral.sh/ruff/rules/unused-variable"}]
                """;
        List<FindingDraft> findings = new RuffAnalyzer(runner, props, mapper).parse(json, "app.py");
        assertThat(findings).singleElement().satisfies(f -> {
            assertThat(f.ruleId()).isEqualTo("ruff:F841");
            assertThat(f.severity()).isEqualTo(Severity.HIGH);
            assertThat(f.category()).isEqualTo(FindingCategory.BUG);
            assertThat(f.lineStart()).isEqualTo(3);
        });
    }

    @Test
    void parsesBanditJson() {
        String json = """
                {"results":[{"test_id":"B602","test_name":"subprocess_popen_with_shell_equals_true",
                  "issue_text":"subprocess call with shell=True identified","issue_severity":"HIGH",
                  "issue_confidence":"HIGH","line_number":7,"line_range":[7,8],"more_info":"https://bandit"}]}
                """;
        List<FindingDraft> findings = new BanditAnalyzer(runner, props, mapper).parse(json, "app.py");
        assertThat(findings).singleElement().satisfies(f -> {
            assertThat(f.category()).isEqualTo(FindingCategory.SECURITY);
            assertThat(f.severity()).isEqualTo(Severity.HIGH);
            assertThat(f.lineEnd()).isEqualTo(8);
        });
    }

    @Test
    void parsesSemgrepJson() {
        String json = """
                {"results":[{"check_id":"java.lang.security.audit.sqli.jdbc-sqli","start":{"line":4},"end":{"line":5},
                  "extra":{"message":"SQL injection","severity":"ERROR","metadata":{"category":"security"}}}]}
                """;
        List<FindingDraft> findings = new SemgrepAnalyzer(runner, props, mapper).parse(json, "A.java");
        assertThat(findings).singleElement().satisfies(f -> {
            assertThat(f.title()).isEqualTo("Semgrep: jdbc-sqli");
            assertThat(f.severity()).isEqualTo(Severity.HIGH);
            assertThat(f.category()).isEqualTo(FindingCategory.SECURITY);
        });
    }

    @Test
    void malformedToolOutputYieldsNoFindings() {
        assertThat(new RuffAnalyzer(runner, props, mapper).parse("not json", "a.py")).isEmpty();
    }
}
