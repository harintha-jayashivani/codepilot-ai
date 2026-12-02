package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record AiBugDetectionResult(
        @JsonPropertyDescription("Overall risk summary in 2-5 sentences") String summary,
        @JsonPropertyDescription("Interpretation of each deterministic static-analysis finding supplied in the prompt")
        List<AiStaticAssessment> staticAssessments,
        @JsonPropertyDescription("Additional potential bugs NOT already covered by the static findings")
        List<AiFinding> findings) {
}
