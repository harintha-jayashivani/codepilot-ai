package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record AiTestGenerationResult(
        @JsonPropertyDescription("Test framework used") String framework,
        @JsonPropertyDescription("Dependencies/setup needed to run the tests") String setupNotes,
        List<AiTestCase> tests,
        @JsonPropertyDescription("A complete, compilable test file containing every test case") String completeTestFile) {

    public record AiTestCase(
            String name,
            @JsonPropertyDescription("One of NORMAL, EDGE_CASE, BOUNDARY, INVALID_INPUT, EXCEPTION") String type,
            @JsonPropertyDescription("What behaviour the test verifies") String description,
            @JsonPropertyDescription("The test method/function code") String code,
            @JsonPropertyDescription("Why this test is valuable") String explanation) { }
}
