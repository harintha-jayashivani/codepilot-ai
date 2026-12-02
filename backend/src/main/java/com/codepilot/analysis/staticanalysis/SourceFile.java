package com.codepilot.analysis.staticanalysis;

import com.codepilot.common.Language;

public record SourceFile(String fileName, Language language, String content) {

    public int lineCount() {
        return content.isEmpty() ? 0 : content.split("\n", -1).length;
    }
}
