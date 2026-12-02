package com.codepilot.analysis.dto;

import com.codepilot.analysis.AnalysisFinding;
import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;

public record FindingResponse(
        Long id,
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

    public static FindingResponse from(AnalysisFinding f) {
        return new FindingResponse(f.getId(), f.getSource(), f.getRuleId(), f.getTitle(), f.getDescription(),
                f.getSeverity(), f.getCategory(), f.getFileName(), f.getLineStart(), f.getLineEnd(),
                f.getExplanation(), f.getRecommendation(), f.getSuggestedCode());
    }
}
