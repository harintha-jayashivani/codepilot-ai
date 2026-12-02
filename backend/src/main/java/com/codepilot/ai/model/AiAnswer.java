package com.codepilot.ai.model;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record AiAnswer(@JsonPropertyDescription("Answer in Markdown") String answer) {
}
