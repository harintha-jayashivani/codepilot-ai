package com.codepilot.analysis;

import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/**
 * Deterministic "static quality score". See docs/quality-score.md.
 *
 * <pre>
 *   penalty = Σ weight(severity) over STATIC findings
 *   weight  = CRITICAL 20, HIGH 10, MEDIUM 4, LOW 1, INFO 0
 *   size    = max(lines, 100) / 100
 *   score   = clamp(round(100 - penalty / size), 0, 100)
 * </pre>
 *
 * Only deterministic findings are used, so the same code always receives the same score.
 * AI findings are excluded because model output is not reproducible.
 */
@Component
public class QualityScoreCalculator {

    static final Map<Severity, Integer> WEIGHTS = Map.of(
            Severity.CRITICAL, 20, Severity.HIGH, 10, Severity.MEDIUM, 4, Severity.LOW, 1, Severity.INFO, 0);

    public int score(List<FindingDraft> findings, int lineCount) {
        int penalty = findings.stream()
                .filter(f -> f.source() == FindingSource.STATIC)
                .mapToInt(f -> WEIGHTS.get(f.severity()))
                .sum();
        double size = Math.max(lineCount, 100) / 100.0;
        long score = Math.round(100 - penalty / size);
        return (int) Math.max(0, Math.min(100, score));
    }
}
