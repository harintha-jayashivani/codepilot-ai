package com.codepilot.analysis.dto;

import com.codepilot.analysis.AnalysisStatus;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import java.time.Instant;
import java.util.Map;

public record AnalysisSummaryResponse(
        Long id,
        AnalysisType type,
        Language language,
        String title,
        String fileName,
        AnalysisStatus status,
        Integer qualityScore,
        long findingCount,
        Map<Severity, Long> severityCounts,
        Long repositoryId,
        Instant createdAt) {
}
