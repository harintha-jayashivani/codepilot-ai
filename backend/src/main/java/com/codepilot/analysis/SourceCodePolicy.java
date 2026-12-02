package com.codepilot.analysis;

import com.codepilot.common.Language;
import com.codepilot.config.AnalysisProperties;
import com.codepilot.exception.ApiException;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Validation for submitted source code and file names ("safe upload validation").
 */
@Component
public class SourceCodePolicy {

    private static final Pattern SAFE_FILE_NAME = Pattern.compile("^[A-Za-z0-9._\\-/ ]{1,255}$");

    private final AnalysisProperties properties;

    public SourceCodePolicy(AnalysisProperties properties) {
        this.properties = properties;
    }

    public String normalize(String code) {
        if (code == null || code.isBlank()) {
            throw ApiException.badRequest("Source code must not be empty");
        }
        String normalized = code.replace("\r\n", "\n").replace('\r', '\n');
        if (normalized.length() > properties.maxSourceChars()) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "SOURCE_TOO_LARGE",
                    "Source code exceeds the limit of " + properties.maxSourceChars() + " characters");
        }
        if (normalized.indexOf('\0') >= 0 || looksBinary(normalized)) {
            throw ApiException.badRequest("Binary content is not supported");
        }
        return normalized;
    }

    public String validateFileName(String fileName, Language language) {
        if (fileName == null || fileName.isBlank()) {
            return null;
        }
        String trimmed = fileName.trim();
        if (!SAFE_FILE_NAME.matcher(trimmed).matches() || trimmed.contains("..")) {
            throw ApiException.badRequest("Invalid file name");
        }
        Language detected = Language.fromFileName(trimmed)
                .orElseThrow(() -> ApiException.badRequest("Unsupported file type. Supported: .java, .py, .js, .jsx, .ts, .tsx"));
        if (detected != language) {
            throw ApiException.badRequest("File extension does not match the selected language");
        }
        return trimmed;
    }

    private static boolean looksBinary(String s) {
        int control = 0;
        int limit = Math.min(s.length(), 4000);
        for (int i = 0; i < limit; i++) {
            char c = s.charAt(i);
            if (c < 0x09 || (c > 0x0D && c < 0x20)) {
                control++;
            }
        }
        return limit > 0 && control * 100 / limit > 1;
    }
}
