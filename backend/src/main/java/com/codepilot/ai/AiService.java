package com.codepilot.ai;

import com.codepilot.config.AiProperties;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Entry point used by feature services. Selects the configured provider, enforces input-size
 * limits and logs usage. Business logic never talks to a provider implementation directly.
 */
@Service
public class AiService {

    private static final Logger log = LoggerFactory.getLogger(AiService.class);

    private final AiProvider provider;
    private final AiProperties properties;
    private final PromptBuilder promptBuilder;

    public AiService(List<AiProvider> providers, AiProperties properties, PromptBuilder promptBuilder) {
        this.properties = properties;
        this.promptBuilder = promptBuilder;
        this.provider = providers.stream()
                .filter(p -> p.name().equalsIgnoreCase(properties.provider()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Unknown AI provider: " + properties.provider()));
    }

    public boolean isAvailable() {
        return provider.isConfigured();
    }

    public String providerName() {
        return provider.name();
    }

    public String model() {
        return provider.model();
    }

    public PromptBuilder prompts() {
        return promptBuilder;
    }

    public <T> AiResponse<T> generate(String template, Map<String, String> variables, Class<T> type) {
        AiPrompt prompt = promptBuilder.build(template, variables);
        int size = prompt.user().length();
        if (size > properties.maxInputChars() + 20_000) {
            throw new AiProviderException(AiProviderException.Kind.INPUT_TOO_LARGE,
                    "Input is too large for AI analysis (" + size + " characters).");
        }
        long start = System.nanoTime();
        AiResponse<T> response = provider.generate(prompt, type);
        log.info("AI call template={} provider={} model={} inputTokens={} outputTokens={} durationMs={}",
                template, response.provider(), response.model(), response.inputTokens(), response.outputTokens(),
                (System.nanoTime() - start) / 1_000_000);
        return response;
    }
}
