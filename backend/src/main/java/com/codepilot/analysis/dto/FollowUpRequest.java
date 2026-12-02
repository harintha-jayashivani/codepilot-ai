package com.codepilot.analysis.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record FollowUpRequest(@NotBlank @Size(max = 2000) String question) {
}
