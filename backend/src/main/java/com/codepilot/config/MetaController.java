package com.codepilot.config;

import com.codepilot.ai.AiService;
import com.codepilot.analysis.staticanalysis.ExternalToolRunner;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.ArrayList;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/meta")
@Tag(name = "Meta")
public class MetaController {

    private final AiService ai;
    private final GitHubProperties gitHub;
    private final AnalysisProperties analysis;
    private final ExternalToolRunner tools;

    public MetaController(AiService ai, GitHubProperties gitHub, AnalysisProperties analysis, ExternalToolRunner tools) {
        this.ai = ai;
        this.gitHub = gitHub;
        this.analysis = analysis;
        this.tools = tools;
    }

    public record Capabilities(boolean aiAvailable, String aiProvider, String aiModel, boolean githubOAuthConfigured,
                               List<String> staticTools, int maxSourceChars) { }

    @GetMapping("/capabilities")
    @Operation(summary = "Which optional integrations are configured on this server")
    public Capabilities capabilities() {
        List<String> staticTools = new ArrayList<>(List.of("codepilot-rules", "codepilot-duplication"));
        if (analysis.ruffEnabled() && tools.isAvailable("ruff")) {
            staticTools.add("ruff");
        }
        if (analysis.banditEnabled() && tools.isAvailable("bandit")) {
            staticTools.add("bandit");
        }
        if (analysis.semgrepEnabled() && tools.isAvailable("semgrep")) {
            staticTools.add("semgrep");
        }
        return new Capabilities(ai.isAvailable(), ai.providerName(), ai.isAvailable() ? ai.model() : null,
                gitHub.isOAuthConfigured(), staticTools, analysis.maxSourceChars());
    }
}
