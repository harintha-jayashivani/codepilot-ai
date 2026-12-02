package com.codepilot.analysis;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Removes likely secrets from source before it is sent to the AI provider or stored.
 * Line structure is preserved so that line numbers remain valid.
 */
@Component
public class SecretRedactor {

    static final String REDACTED = "[REDACTED]";

    private static final List<Pattern> VALUE_PATTERNS = List.of(
            // key = "value" style assignments; group 2 is the secret value
            Pattern.compile("(?i)(\\b(?:password|passwd|pwd|secret|api[_-]?key|access[_-]?token|auth[_-]?token|client[_-]?secret|private[_-]?key)\\w*[\"']?\\s*[:=]\\s*[\"'])([^\"'\\n]{4,})([\"'])"));

    private static final List<Pattern> TOKEN_PATTERNS = List.of(
            Pattern.compile("\\bAKIA[0-9A-Z]{16}\\b"),
            Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{36,}\\b"),
            Pattern.compile("\\bsk-[A-Za-z0-9_-]{20,}\\b"),
            Pattern.compile("\\bxox[baprs]-[A-Za-z0-9-]{10,}\\b"),
            Pattern.compile("\\beyJ[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\.[A-Za-z0-9_-]{10,}\\b"));

    private static final Pattern PRIVATE_KEY = Pattern.compile(
            "-----BEGIN ([A-Z ]*)PRIVATE KEY-----[\\s\\S]*?-----END \\1PRIVATE KEY-----");

    public String redact(String source) {
        String result = source;
        Matcher pk = PRIVATE_KEY.matcher(result);
        StringBuilder sb = new StringBuilder();
        while (pk.find()) {
            String block = pk.group();
            long newlines = block.chars().filter(c -> c == '\n').count();
            pk.appendReplacement(sb, Matcher.quoteReplacement(REDACTED + "\n".repeat((int) newlines)));
        }
        pk.appendTail(sb);
        result = sb.toString();
        for (Pattern p : VALUE_PATTERNS) {
            result = p.matcher(result).replaceAll("$1" + Matcher.quoteReplacement(REDACTED) + "$3");
        }
        for (Pattern p : TOKEN_PATTERNS) {
            result = p.matcher(result).replaceAll(Matcher.quoteReplacement(REDACTED));
        }
        return result;
    }
}
