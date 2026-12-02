package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AiStaticAssessment(
        @JsonPropertyDescription("The numeric id of the static finding being assessed") int staticFindingId,
        @JsonPropertyDescription("One of LIKELY_REAL, LIKELY_FALSE_POSITIVE, NEEDS_CONTEXT") String verdict,
        @JsonPropertyDescription("One-sentence justification") String note) {
}
