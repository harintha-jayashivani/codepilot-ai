package com.codepilot.ai.anthropic;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.anthropic.core.JsonValue;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.errors.BadRequestException;
import com.anthropic.errors.GatewayTimeoutException;
import com.anthropic.errors.PermissionDeniedException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.errors.RequestTimeoutException;
import com.anthropic.errors.UnauthorizedException;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessage;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.StructuredOutputConfig;
import com.codepilot.ai.AiPrompt;
import com.codepilot.ai.AiProvider;
import com.codepilot.ai.AiProviderException;
import com.codepilot.ai.AiProviderException.Kind;
import com.codepilot.ai.AiResponse;
import com.codepilot.config.AiProperties;
import java.io.InterruptedIOException;
import java.time.Duration;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Claude implementation of {@link AiProvider} using the official Anthropic Java SDK and
 * structured outputs (JSON schema derived from the response record type).
 */
@Component
public class AnthropicAiProvider implements AiProvider {

    private static final Logger log = LoggerFactory.getLogger(AnthropicAiProvider.class);
    private static final String FALLBACK_BETA = "server-side-fallback-2026-07-01";

    private final AiProperties properties;
    private final AnthropicClient client;

    public AnthropicAiProvider(AiProperties properties) {
        this.properties = properties;
        this.client = properties.isConfigured()
                ? AnthropicOkHttpClient.builder()
                    .apiKey(properties.apiKey())
                    .timeout(Duration.ofSeconds(properties.timeoutSeconds()))
                    .maxRetries(properties.maxRetries())
                    .build()
                : null;
    }

    @Override
    public String name() {
        return "anthropic";
    }

    @Override
    public boolean isConfigured() {
        return client != null;
    }

    @Override
    public String model() {
        return properties.model();
    }

    @Override
    public <T> AiResponse<T> generate(AiPrompt prompt, Class<T> responseType) {
        if (client == null) {
            throw new AiProviderException(Kind.NOT_CONFIGURED,
                    "AI provider is not configured. Set ANTHROPIC_API_KEY on the backend.");
        }
        StructuredMessageCreateParams.Builder<T> builder = MessageCreateParams.builder()
                .model(properties.model())
                .maxTokens(properties.maxOutputTokens())
                .system(prompt.system())
                .addUserMessage(prompt.user())
                .outputConfig(StructuredOutputConfig.<T>builder()
                        .format(responseType)
                        .effort(OutputConfig.Effort.of(properties.effort().toLowerCase(Locale.ROOT)))
                        .build());
        if (properties.refusalFallback()) {
            // Server-side refusal fallback: if a safety classifier declines, the API retries on a
            // suitable fallback model instead of returning an empty refusal.
            builder.putAdditionalHeader("anthropic-beta", FALLBACK_BETA)
                    .putAdditionalBodyProperty("fallbacks", JsonValue.from("default"));
        }

        StructuredMessage<T> message;
        try {
            message = client.messages().create(builder.build());
        } catch (RateLimitException ex) {
            throw new AiProviderException(Kind.RATE_LIMITED, "AI provider rate limit reached. Please retry shortly.", ex);
        } catch (RequestTimeoutException | GatewayTimeoutException ex) {
            throw new AiProviderException(Kind.TIMEOUT, "AI provider timed out.", ex);
        } catch (UnauthorizedException | PermissionDeniedException ex) {
            log.error("Anthropic rejected the configured credentials (status {})", ex.statusCode());
            throw new AiProviderException(Kind.UNAVAILABLE, "AI provider rejected the configured credentials.", ex);
        } catch (BadRequestException ex) {
            String msg = String.valueOf(ex.getMessage()).toLowerCase(Locale.ROOT);
            if (msg.contains("too long") || msg.contains("context") || msg.contains("max_tokens")) {
                throw new AiProviderException(Kind.INPUT_TOO_LARGE, "Input exceeds the AI model's limits.", ex);
            }
            log.error("Anthropic rejected the request: {}", ex.getMessage());
            throw new AiProviderException(Kind.UNAVAILABLE, "AI provider rejected the request.", ex);
        } catch (AnthropicServiceException ex) {
            throw new AiProviderException(Kind.UNAVAILABLE,
                    "AI provider is temporarily unavailable (status " + ex.statusCode() + ").", ex);
        } catch (AnthropicIoException ex) {
            if (ex.getCause() instanceof InterruptedIOException) {
                throw new AiProviderException(Kind.TIMEOUT, "AI provider timed out.", ex);
            }
            throw new AiProviderException(Kind.UNAVAILABLE, "Could not reach the AI provider.", ex);
        }

        StopReason stopReason = message.stopReason().orElse(null);
        if (StopReason.REFUSAL.equals(stopReason)) {
            throw new AiProviderException(Kind.REFUSED, "The AI model declined to analyse this input.");
        }
        if (StopReason.MAX_TOKENS.equals(stopReason)) {
            throw new AiProviderException(Kind.INVALID_RESPONSE,
                    "The AI response was truncated. Try submitting a smaller piece of code.");
        }

        T value;
        try {
            value = message.content().stream()
                    .flatMap(block -> block.text().stream())
                    .map(textBlock -> textBlock.text())
                    .findFirst()
                    .orElseThrow(() -> new AiProviderException(Kind.INVALID_RESPONSE,
                            "AI response did not contain structured output."));
        } catch (AnthropicInvalidDataException ex) {
            throw new AiProviderException(Kind.INVALID_RESPONSE, "AI response did not match the expected schema.", ex);
        }

        long in = message.usage().inputTokens();
        long out = message.usage().outputTokens();
        return new AiResponse<>(value, name(), message.model().asString(), in, out);
    }
}
