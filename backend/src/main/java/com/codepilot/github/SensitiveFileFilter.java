package com.codepilot.github;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Prevents secrets, environment files, credentials and vendored/build output from ever being
 * fetched from a repository or shown in the UI.
 */
@Component
public class SensitiveFileFilter {

    private static final List<Pattern> SENSITIVE = List.of(
            Pattern.compile("(^|/)\\.env(\\..*)?$"),
            Pattern.compile("(^|/)[^/]*\\.env$"),
            Pattern.compile("\\.(pem|key|p12|pfx|jks|keystore|crt|cer|der|asc|gpg|kdbx|tfstate|tfvars)$"),
            Pattern.compile("(^|/)id_(rsa|dsa|ecdsa|ed25519)(\\.pub)?$"),
            Pattern.compile("(^|/)(\\.npmrc|\\.pypirc|\\.netrc|\\.git-credentials|\\.htpasswd|\\.dockercfg)$"),
            Pattern.compile("(^|/)[^/]*(secret|credential|password|passwd)[^/]*$"),
            Pattern.compile("(^|/)service[-_]?account[^/]*\\.json$"),
            Pattern.compile("(^|/)master\\.key$"),
            Pattern.compile("(^|/)\\.aws/"),
            Pattern.compile("(^|/)\\.ssh/"));

    private static final List<Pattern> IGNORED_DIRS = List.of(
            Pattern.compile("(^|/)(\\.git|node_modules|vendor|dist|build|target|out|\\.next|\\.venv|venv|__pycache__|coverage|\\.idea|\\.gradle)/"));

    public boolean isSensitive(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        return SENSITIVE.stream().anyMatch(rx -> rx.matcher(p).find());
    }

    public boolean isIgnored(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        return IGNORED_DIRS.stream().anyMatch(rx -> rx.matcher(p + (p.endsWith("/") ? "" : "/")).find());
    }

    public boolean isAllowed(String path) {
        return !isSensitive(path) && !isIgnored(path);
    }
}
