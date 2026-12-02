package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.FindingDraft;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Runs every applicable deterministic analyser and merges the results.
 */
@Service
public class StaticAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(StaticAnalysisService.class);
    private final List<StaticAnalyzer> analyzers;

    public StaticAnalysisService(List<StaticAnalyzer> analyzers) {
        this.analyzers = analyzers;
    }

    public record Result(List<FindingDraft> findings, List<String> toolsUsed) { }

    public Result analyze(SourceFile file) {
        List<FindingDraft> all = new ArrayList<>();
        List<String> used = new ArrayList<>();
        for (StaticAnalyzer analyzer : analyzers) {
            if (!analyzer.supports(file)) {
                continue;
            }
            try {
                all.addAll(analyzer.analyze(file));
                used.add(analyzer.name());
            } catch (RuntimeException ex) {
                log.warn("Static analyser {} failed: {}", analyzer.name(), ex.getMessage());
            }
        }
        Set<String> seen = new HashSet<>();
        List<FindingDraft> deduped = all.stream()
                .filter(f -> seen.add(f.lineStart() + "|" + f.category() + "|" + f.title()))
                .sorted(Comparator.comparing(FindingDraft::severity)
                        .thenComparing(f -> f.lineStart() == null ? Integer.MAX_VALUE : f.lineStart()))
                .toList();
        return new Result(deduped, used);
    }
}
