package com.codepilot.ai;

/**
 * A rendered prompt. {@code system} carries trusted operator instructions; {@code user}
 * carries the task plus untrusted, delimited source code.
 */
public record AiPrompt(String system, String user) {
}
