package com.codepilot.analysis.staticanalysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.Language;
import java.util.List;
import org.junit.jupiter.api.Test;

class DuplicationDetectorTest {

    private final DuplicationDetector detector = new DuplicationDetector();

    private static final String BLOCK = """
                total = total + price * quantity;
                discount = computeDiscount(total);
                total = total - discount;
                tax = total * TAX_RATE;
                total = total + tax;
                log.info("Total computed");
            """;

    @Test
    void detectsRepeatedBlockAndReportsBothLocations() {
        String code = "void a() {\n" + BLOCK + "}\nvoid b() {\n" + BLOCK + "}\n";
        List<FindingDraft> findings = detector.analyze(new SourceFile("A.java", Language.JAVA, code));
        assertThat(findings).hasSize(1);
        FindingDraft f = findings.get(0);
        assertThat(f.category()).isEqualTo(FindingCategory.DUPLICATION);
        assertThat(f.lineStart()).isEqualTo(10);
        assertThat(f.description()).contains("duplicate lines 2-7");
    }

    @Test
    void ignoresWhitespaceDifferences() {
        String code = BLOCK + "\n" + BLOCK.replace("    ", "\t");
        assertThat(detector.analyze(new SourceFile("A.java", Language.JAVA, code))).hasSize(1);
    }

    @Test
    void noDuplicationInUniqueCode() {
        String code = "int a = computeA();\nint b = computeB();\nint c = computeC();\nint d = computeD();\nint e = computeE();\n";
        assertThat(detector.analyze(new SourceFile("A.java", Language.JAVA, code))).isEmpty();
    }
}
