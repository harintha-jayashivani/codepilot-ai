package com.codepilot.ai;

public record AiResponse<T>(T value, String provider, String model, long inputTokens, long outputTokens) {
}
