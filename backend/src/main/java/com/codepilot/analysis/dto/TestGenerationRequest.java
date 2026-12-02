package com.codepilot.analysis.dto;

import com.codepilot.common.Language;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TestGenerationRequest(
        @NotNull Language language,
        @NotBlank @Size(max = 200_000) String code,
        @Size(max = 255) String fileName,
        @Size(max = 255) String title,
        TestFramework framework) {

    public enum TestFramework { JUNIT5, PYTEST, JEST, VITEST }
}
