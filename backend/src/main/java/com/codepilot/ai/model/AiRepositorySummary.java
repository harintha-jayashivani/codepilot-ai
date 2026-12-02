package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record AiRepositorySummary(
        @JsonPropertyDescription("What the repository does, based on the provided files") String summary,
        @JsonPropertyDescription("Architecture and structure observations") String architecture,
        List<String> technologies,
        List<String> strengths,
        List<String> risks,
        @JsonPropertyDescription("Notable issues across the analysed files; set fileName on each") List<AiFinding> findings) {
}
