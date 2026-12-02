package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import com.codepilot.config.AnalysisProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/** Adapter for Bandit, the Python security linter (https://bandit.readthedocs.io/). */
@Component
public class BanditAnalyzer implements StaticAnalyzer {

    private final ExternalToolRunner runner;
    private final AnalysisProperties properties;
    private final ObjectMapper mapper;

    public BanditAnalyzer(ExternalToolRunner runner, AnalysisProperties properties, ObjectMapper mapper) {
        this.runner = runner;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "bandit";
    }

    @Override
    public boolean supports(SourceFile file) {
        return properties.banditEnabled() && file.language() == Language.PYTHON && runner.isAvailable("bandit");
    }

    @Override
    public List<FindingDraft> analyze(SourceFile file) {
        return runner.run(RuffAnalyzer.withExtension(file.fileName(), ".py"), file.content(),
                        List.of("bandit", "-f", "json", "-q", "{file}"), properties.toolTimeoutSeconds())
                .map(r -> parse(r.stdout(), file.fileName()))
                .orElse(List.of());
    }

    List<FindingDraft> parse(String json, String fileName) {
        List<FindingDraft> out = new ArrayList<>();
        try {
            for (JsonNode n : mapper.readTree(json).path("results")) {
                String id = n.path("test_id").asText("B000");
                int line = n.path("line_number").asInt(0);
                JsonNode range = n.path("line_range");
                int end = range.isArray() && !range.isEmpty() ? range.get(range.size() - 1).asInt(line) : line;
                out.add(new FindingDraft(FindingSource.STATIC, "bandit:" + id,
                        "Bandit " + id + ": " + n.path("test_name").asText(""),
                        n.path("issue_text").asText(), Severity.parseLenient(n.path("issue_severity").asText("LOW")),
                        FindingCategory.SECURITY, fileName, line > 0 ? line : null, line > 0 ? Math.max(line, end) : null,
                        "Confidence: " + n.path("issue_confidence").asText("UNKNOWN"),
                        n.hasNonNull("more_info") ? "See " + n.path("more_info").asText() : null, null));
            }
        } catch (Exception ex) {
            return List.of();
        }
        return out;
    }
}
