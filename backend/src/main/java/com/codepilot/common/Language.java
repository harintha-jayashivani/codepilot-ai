package com.codepilot.common;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

public enum Language {
    JAVA(Set.of("java")),
    PYTHON(Set.of("py")),
    JAVASCRIPT(Set.of("js", "jsx", "mjs", "cjs")),
    TYPESCRIPT(Set.of("ts", "tsx")),
    /** Used for repository analyses spanning several languages. */
    MIXED(Set.of());

    private final Set<String> extensions;

    Language(Set<String> extensions) {
        this.extensions = extensions;
    }

    public Set<String> extensions() {
        return extensions;
    }

    public static Optional<Language> fromFileName(String fileName) {
        if (fileName == null) {
            return Optional.empty();
        }
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return Optional.empty();
        }
        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        for (Language language : values()) {
            if (language.extensions.contains(ext)) {
                return Optional.of(language);
            }
        }
        return Optional.empty();
    }

    public String displayName() {
        return switch (this) {
            case JAVA -> "Java";
            case PYTHON -> "Python";
            case JAVASCRIPT -> "JavaScript";
            case TYPESCRIPT -> "TypeScript";
            case MIXED -> "Mixed";
        };
    }
}
