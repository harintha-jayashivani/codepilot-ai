package com.codepilot.integration;

import com.codepilot.ai.AiPrompt;
import com.codepilot.ai.AiProvider;
import com.codepilot.ai.AiProviderException;
import com.codepilot.ai.AiResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Test double for the external LLM API. Tests program a response or a failure per call.
 */
public class StubAiProvider implements AiProvider {

    private Function<Class<?>, Object> responder = type -> {
        throw new AiProviderException(AiProviderException.Kind.UNAVAILABLE, "No stub response configured");
    };
    private final List<AiPrompt> prompts = new ArrayList<>();

    public void respondWith(Function<Class<?>, Object> responder) {
        this.responder = responder;
    }

    public void failWith(AiProviderException.Kind kind) {
        this.responder = type -> {
            throw new AiProviderException(kind, "stubbed " + kind);
        };
    }

    public List<AiPrompt> prompts() {
        return prompts;
    }

    public void reset() {
        prompts.clear();
        failWith(AiProviderException.Kind.UNAVAILABLE);
    }

    @Override
    public String name() {
        return "stub";
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public String model() {
        return "stub-model";
    }

    @Override
    public <T> AiResponse<T> generate(AiPrompt prompt, Class<T> responseType) {
        prompts.add(prompt);
        Object value = responder.apply(responseType);
        return new AiResponse<>(responseType.cast(value), "stub", "stub-model", 42, 24);
    }
}
