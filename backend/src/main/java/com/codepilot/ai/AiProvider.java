package com.codepilot.ai;

/**
 * Abstraction over an LLM provider. Implementations must return a value already
 * deserialised into {@code responseType}; business-level validation is done by callers
 * through {@link AiResponseValidator}.
 */
public interface AiProvider {

    String name();

    boolean isConfigured();

    String model();

    <T> AiResponse<T> generate(AiPrompt prompt, Class<T> responseType);
}
