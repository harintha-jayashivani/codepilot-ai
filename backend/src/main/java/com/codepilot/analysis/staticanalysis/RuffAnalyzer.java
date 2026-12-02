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

/** Adapter for the Ruff Python linter (https://docs.astral.sh/ruff/). */
@Component
public class RuffAnalyzer implements StaticAnalyzer {

    private final ExternalToolRunner runner;
    private final AnalysisProperties properties;
    private final ObjectMapper mapper;

    public RuffAnalyzer(ExternalToolRunner runner, AnalysisProperties properties, ObjectMapper mapper) {
        this.runner = runner;
        this.properties = properties;
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "ruff";
    }

    @Override
    public boolean supports(SourceFile file) {
        return properties.ruffEnabled() && file.language() == Language.PYTHON && runner.isAvailable("ruff");
    }

    @Override
    public List<FindingDraft> analyze(SourceFile file) {
        return runner.run(withExtension(file.fileName(), ".py"), file.content(),
                        List.of("ruff", "check", "--no-cache", "--isolated", "--select", "E,F,B,SIM,PL,UP",
                                "--output-format", "json", "--exit-zero", "{file}"),
                        properties.toolTimeoutSeconds())
                .map(r -> parse(r.stdout(), file.fileName()))
                .orElse(List.of());
    }

    List<FindingDraft> parse(String json, String fileName) {
        List<FindingDraft> out = new ArrayList<>();
        try {
            for (JsonNode n : mapper.readTree(json)) {
                String code = n.path("code").asText("RUFF");
                int row = n.path("location").path("row").asInt(0);
                int endRow = n.path("end_location").path("row").asInt(row);
                String message = n.path("message").asText();
                String title = code + ": " + (message.length() > 100 ? message.substring(0, 100) + "…" : message);
                out.add(new FindingDraft(FindingSource.STATIC, "ruff:" + code, title, message, severity(code), category(code), fileName,
                        row > 0 ? row : null, row > 0 ? Math.max(row, endRow) : null, null,
                        n.path("url").asText(null) == null ? null : "See " + n.path("url").asText(), null));
            }
        } catch (Exception ex) {
            return List.of();
        }
        return out;
    }

    private static Severity severity(String code) {
        if (code.startsWith("F")) {
            return Severity.HIGH;
        }
        if (code.startsWith("B") || code.startsWith("PLE")) {
            return Severity.MEDIUM;
        }
        return Severity.LOW;
    }

    private static FindingCategory category(String code) {
        if (code.startsWith("F") || code.startsWith("B") || code.startsWith("PLE")) {
            return FindingCategory.BUG;
        }
        if (code.startsWith("SIM") || code.startsWith("PLR")) {
            return FindingCategory.MAINTAINABILITY;
        }
        if (code.startsWith("E")) {
            return FindingCategory.READABILITY;
        }
        return FindingCategory.BEST_PRACTICE;
    }

    static String withExtension(String name, String ext) {
        String base = name == null || name.isBlank() ? "snippet" : name;
        return base.endsWith(ext) ? base : base + ext;
    }
}
