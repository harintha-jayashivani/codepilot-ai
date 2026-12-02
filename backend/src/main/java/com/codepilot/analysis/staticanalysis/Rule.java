package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A regex rule evaluated against comment-stripped source (or raw source when {@code matchRaw}).
 */
record Rule(
        String id,
        Set<Language> languages,
        Pattern pattern,
        Severity severity,
        FindingCategory category,
        String title,
        String description,
        String recommendation,
        boolean matchRaw) {

    static Rule of(String id, Set<Language> languages, String regex, Severity severity, FindingCategory category,
                   String title, String description, String recommendation) {
        return new Rule(id, languages, Pattern.compile(regex, Pattern.MULTILINE), severity, category, title,
                description, recommendation, false);
    }

    static Rule raw(String id, Set<Language> languages, String regex, Severity severity, FindingCategory category,
                    String title, String description, String recommendation) {
        return new Rule(id, languages, Pattern.compile(regex, Pattern.MULTILINE), severity, category, title,
                description, recommendation, true);
    }
}
