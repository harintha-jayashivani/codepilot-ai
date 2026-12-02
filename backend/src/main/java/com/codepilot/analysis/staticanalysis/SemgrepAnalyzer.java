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
import java.util.Map;
import org.springframework.stereotype.Component;

/** Adapter for Semgrep (https://semgrep.dev). Disabled by default because rule packs require network access. */
@Component
public class SemgrepAnalyzer implements StaticAnalyzer {

    private static final Map<Language, String> EXTENSIONS = Map.of(
            Language.JAVA, ".java", Language.PYTHON, ".py", Language.JAVASCRIPT, ".js", Language.TYPESCRIPT, ".ts");

    private final ExternalToolRunner runner;
    private final AnalysisProperties properties;
    private final ObjectMapper mapper;

    public SemgrepAnalyzer(ExternalToolRunner runner, AnalysisProperties properties, ObjectMapper mapper) {
        this.runner = runner;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "semgrep";
    }

    @Override
    public boolean supports(SourceFile file) {
        return properties.semgrepEnabled() && EXTENSIONS.containsKey(file.language()) && runner.isAvailable("semgrep");
    }

    @Override
    public List<FindingDraft> analyze(SourceFile file) {
        String name = RuffAnalyzer.withExtension(file.fileName(), EXTENSIONS.get(file.language()));
        return runner.run(name, file.content(),
                        List.of("semgrep", "scan", "--config", properties.semgrepConfig(), "--json", "--quiet",
                                "--metrics", "off", "{file}"),
                        Math.max(properties.toolTimeoutSeconds(), 60))
                .map(r -> parse(r.stdout(), file.fileName()))
                .orElse(List.of());
    }

    List<FindingDraft> parse(String json, String fileName) {
        List<FindingDraft> out = new ArrayList<>();
        try {
            for (JsonNode n : mapper.readTree(json).path("results")) {
                String checkId = n.path("check_id").asText("semgrep");
                int line = n.path("start").path("line").asInt(0);
                int end = n.path("end").path("line").asInt(line);
                JsonNode extra = n.path("extra");
                String shortId = checkId.contains(".") ? checkId.substring(checkId.lastIndexOf('.') + 1) : checkId;
                out.add(new FindingDraft(FindingSource.STATIC, "semgrep:" + checkId, "Semgrep: " + shortId,
                        extra.path("message").asText(), severity(extra.path("severity").asText()),
                        category(extra.path("metadata")), fileName, line > 0 ? line : null,
                        line > 0 ? Math.max(line, end) : null, null, null, null));
            }
        } catch (Exception ex) {
            return List.of();
        }
        return out;
    }

    private static Severity severity(String s) {
        return switch (s) {
            case "ERROR" -> Severity.HIGH;
            case "WARNING" -> Severity.MEDIUM;
            default -> Severity.LOW;
        };
    }

    private static FindingCategory category(JsonNode metadata) {
        String category = metadata.path("category").asText("");
        return switch (category) {
            case "security" -> FindingCategory.SECURITY;
            case "performance" -> FindingCategory.PERFORMANCE;
            case "correctness" -> FindingCategory.BUG;
            case "maintainability" -> FindingCategory.MAINTAINABILITY;
            default -> FindingCategory.BEST_PRACTICE;
        };
    }
}
