package com.codepilot.common;

/**
 * A finding before it is persisted. Produced by static analysers and by validated AI output.
 */
public record FindingDraft(
        FindingSource source,
        String ruleId,
        String title,
        String description,
        Severity severity,
        FindingCategory category,
        String fileName,
        Integer lineStart,
        Integer lineEnd,
        String explanation,
        String recommendation,
        String suggestedCode) {

    public FindingDraft withFileName(String newFileName) {
        return new FindingDraft(source, ruleId, title, description, severity, category, newFileName, lineStart, lineEnd,
                explanation, recommendation, suggestedCode);
    }

    public FindingDraft withExplanation(String newExplanation) {
        return new FindingDraft(source, ruleId, title, description, severity, category, fileName, lineStart, lineEnd,
                newExplanation, recommendation, suggestedCode);
    }
}
