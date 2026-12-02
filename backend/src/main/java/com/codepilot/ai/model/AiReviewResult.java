package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record AiReviewResult(
        @JsonPropertyDescription("Overall review summary in 2-5 sentences") String summary,
        @JsonPropertyDescription("Notable things the code does well") List<String> strengths,
        List<AiFinding> findings) {
}
