package com.codepilot.analysis.dto;

import com.codepilot.common.Language;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ExplanationRequest(
        @NotNull Language language,
        @NotBlank @Size(max = 200_000) String code,
        @Size(max = 255) String fileName,
        @Size(max = 255) String title,
        Depth depth) {

    public enum Depth { BEGINNER, INTERMEDIATE, EXPERT }
}
