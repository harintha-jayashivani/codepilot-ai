package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;
import java.util.List;

public record AiExplanationResult(
        @JsonPropertyDescription("General explanation of what the code does") String overview,
        @JsonPropertyDescription("Explanations grouped by line ranges, in order") List<LineExplanation> lineByLine,
        @JsonPropertyDescription("One entry per function/method") List<FunctionExplanation> functions,
        AlgorithmExplanation algorithm,
        @JsonPropertyDescription("Ordered steps describing the execution flow") List<String> executionFlow,
        @JsonPropertyDescription("Imports, libraries and external dependencies used") List<DependencyExplanation> dependencies) {

    public record LineExplanation(int lineStart, int lineEnd, String explanation) { }

    public record FunctionExplanation(
            String name,
            String signature,
            String purpose,
            @JsonPropertyDescription("Description of parameters") String parameters,
            @JsonPropertyDescription("Description of the return value") String returns,
            int lineStart) { }

    public record AlgorithmExplanation(
            @JsonPropertyDescription("Name of the algorithm or pattern, or empty") String name,
            String description,
            @JsonPropertyDescription("Time complexity in Big-O, or empty if not meaningful") String timeComplexity,
            @JsonPropertyDescription("Space complexity in Big-O, or empty if not meaningful") String spaceComplexity) { }

    public record DependencyExplanation(String name, String purpose) { }
}
