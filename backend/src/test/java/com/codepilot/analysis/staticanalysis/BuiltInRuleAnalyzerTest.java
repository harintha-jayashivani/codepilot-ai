package com.codepilot.analysis.staticanalysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BuiltInRuleAnalyzerTest {

    private final BuiltInRuleAnalyzer analyzer = new BuiltInRuleAnalyzer();

    private List<FindingDraft> run(Language language, String code) {
        return analyzer.analyze(new SourceFile("Test", language, code));
    }

    private static List<String> ruleIds(List<FindingDraft> findings) {
        return findings.stream().map(FindingDraft::ruleId).toList();
    }

    @ParameterizedTest(name = "{0}: {2}")
    @CsvSource(delimiter = '|', value = {
            "JAVA|if (name == \"admin\") {}|CP-JAVA-003",
            "JAVA|try { x(); } catch (IOException e) { }|CP-JAVA-001",
            "JAVA|catch (Exception e) { log(e); }|CP-JAVA-002",
            "JAVA|e.printStackTrace();|CP-JAVA-004",
            "JAVA|System.out.println(x);|CP-JAVA-005",
            "JAVA|FileInputStream in = new FileInputStream(f);|CP-JAVA-006",
            "JAVA|if (a.equals(null)) {}|CP-JAVA-008",
            "PYTHON|except:|CP-PY-001",
            "PYTHON|result = eval(user_input)|CP-PY-002",
            "PYTHON|def add(item, items=[]):|CP-PY-003",
            "PYTHON|if x == None:|CP-PY-004",
            "PYTHON|f = open('data.txt')|CP-PY-005",
            "PYTHON|subprocess.run(cmd, shell=True)|CP-PY-006",
            "PYTHON|obj = pickle.loads(blob)|CP-PY-007",
            "PYTHON|from os import *|CP-PY-008",
            "JAVASCRIPT|if (a == b) {}|CP-JS-001",
            "JAVASCRIPT|eval(code);|CP-JS-002",
            "JAVASCRIPT|el.innerHTML = html;|CP-JS-003",
            "JAVASCRIPT|console.log(x);|CP-JS-004",
            "JAVASCRIPT|var x = 1;|CP-JS-005",
            "TYPESCRIPT|function f(x: any) {}|CP-TS-001",
            "TYPESCRIPT|const n = user!.name;|CP-TS-002",
    })
    void detectsRule(Language language, String code, String expectedRule) {
        assertThat(ruleIds(run(language, code))).contains(expectedRule);
    }

    @Test
    void strictEqualityIsNotFlagged() {
        assertThat(ruleIds(run(Language.JAVASCRIPT, "if (a === b && c !== d) {}"))).doesNotContain("CP-JS-001");
    }

    @Test
    void tryWithResourcesIsNotFlagged() {
        String code = "try (FileInputStream in = new FileInputStream(f)) {\n  read(in);\n}";
        assertThat(ruleIds(run(Language.JAVA, code))).doesNotContain("CP-JAVA-006");
    }

    @Test
    void withStatementIsNotFlagged() {
        assertThat(ruleIds(run(Language.PYTHON, "with open('f') as fh:\n    pass"))).doesNotContain("CP-PY-005");
    }

    @Test
    void commentedOutCodeIsIgnored() {
        String code = "// System.out.println(x);\n/* eval(y); */\nint a = 1;";
        assertThat(ruleIds(run(Language.JAVA, code))).doesNotContain("CP-JAVA-005");
    }

    @Test
    void sqlConcatenationIsDetectedEvenWithQuotesInsideTheQuery() {
        String code = "String q = \"SELECT * FROM users WHERE name = '\" + name + \"'\";";
        assertThat(ruleIds(run(Language.JAVA, code))).contains("CP-SEC-004");
    }

    @Test
    void hardcodedSecretAndKeysAreDetectedInRawSource() {
        String code = "# api_key = \"abcdef123456\"\naws = 'AKIAABCDEFGHIJKLMNOP'";
        List<String> ids = ruleIds(run(Language.PYTHON, code));
        assertThat(ids).contains("CP-SEC-001", "CP-SEC-003");
    }

    @Test
    void reportsCorrectLineNumbersAndStaticSource() {
        String code = "int a = 1;\nint b = 2;\nSystem.out.println(a);";
        FindingDraft finding = run(Language.JAVA, code).stream()
                .filter(f -> "CP-JAVA-005".equals(f.ruleId())).findFirst().orElseThrow();
        assertThat(finding.lineStart()).isEqualTo(3);
        assertThat(finding.source()).isEqualTo(FindingSource.STATIC);
        assertThat(finding.fileName()).isEqualTo("Test");
    }

    @Test
    void flagsLongLinesAndDeepNesting() {
        String longLine = "int x = " + "1 + ".repeat(40) + "1;";
        String nested = "                              deep();";
        List<String> ids = ruleIds(run(Language.JAVA, longLine + "\n" + nested));
        assertThat(ids).contains("CP-READ-001", "CP-READ-002");
    }

    @Test
    void capsFindingsPerRule() {
        String code = "System.out.println(1);\n".repeat(50);
        long count = run(Language.JAVA, code).stream().filter(f -> "CP-JAVA-005".equals(f.ruleId())).count();
        assertThat(count).isEqualTo(BuiltInRuleAnalyzer.MAX_PER_RULE);
    }

    @Test
    void cleanCodeProducesNoFindings() {
        String code = """
                public final class Calculator {
                    public int add(int a, int b) {
                        return a + b;
                    }
                }
                """;
        assertThat(run(Language.JAVA, code)).isEmpty();
    }

    @Test
    void lineOfUsesBinarySearch() {
        int[] starts = BuiltInRuleAnalyzer.lineStarts("a\nbb\nccc");
        assertThat(BuiltInRuleAnalyzer.lineOf(starts, 0)).isEqualTo(1);
        assertThat(BuiltInRuleAnalyzer.lineOf(starts, 2)).isEqualTo(2);
        assertThat(BuiltInRuleAnalyzer.lineOf(starts, 6)).isEqualTo(3);
    }
}
