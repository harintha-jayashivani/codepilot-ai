package com.codepilot.ai;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Renders prompt templates from {@code classpath:prompts/}. Untrusted content is wrapped in
 * boundary markers containing a random nonce so that submitted code cannot forge a closing marker.
 */
@Component
public class PromptBuilder {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{(\\w+)}}");
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public AiPrompt build(String templateName, Map<String, String> variables) {
        String system = template("system");
        String body = template(templateName);
        Matcher matcher = PLACEHOLDER.matcher(body);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String key = matcher.group(1);
            String value = variables.get(key);
            if (value == null) {
                throw new IllegalArgumentException("Missing prompt variable: " + key);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return new AiPrompt(system, out.toString());
    }

    /** Wraps source code with line numbers inside a nonce-delimited untrusted block. */
    public String untrustedCode(String label, String code) {
        StringBuilder numbered = new StringBuilder();
        String[] lines = code.split("\n", -1);
        for (int i = 0; i < lines.length; i++) {
            numbered.append(i + 1).append("| ").append(lines[i]).append('\n');
        }
        return untrusted(label, numbered.toString());
    }

    /** Wraps arbitrary untrusted text inside a nonce-delimited block. */
    public String untrusted(String label, String content) {
        String nonce = HexFormat.of().formatHex(nonceBytes());
        String marker = "UNTRUSTED_" + sanitizeLabel(label) + "_" + nonce;
        return "<<<" + marker + "\n" + content.replace(marker, "[removed]") + "\n" + marker + ">>>";
    }

    private byte[] nonceBytes() {
        byte[] bytes = new byte[8];
        random.nextBytes(bytes);
        return bytes;
    }

    private static String sanitizeLabel(String label) {
        String cleaned = label.toUpperCase().replaceAll("[^A-Z0-9]+", "_");
        return cleaned.length() > 40 ? cleaned.substring(0, 40) : cleaned;
    }

    private String template(String name) {
        return cache.computeIfAbsent(name, n -> {
            try (InputStream in = new ClassPathResource("prompts/" + n + ".md").getInputStream()) {
                return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ex) {
                throw new UncheckedIOException("Prompt template not found: " + n, ex);
            }
        });
    }
}
