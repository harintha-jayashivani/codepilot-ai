package com.codepilot.analysis.dto;

import com.codepilot.analysis.AnalysisStatus;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.Language;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.List;

public record AnalysisDetailResponse(
        Long id,
        AnalysisType type,
        Language language,
        String title,
        String fileName,
        String sourceCode,
        int lineCount,
        AnalysisStatus status,
        String summary,
        Integer qualityScore,
        JsonNode result,
        List<FindingResponse> findings,
        List<GeneratedTestResponse> tests,
        List<MessageResponse> messages,
        Long repositoryId,
        String aiProvider,
        String aiModel,
        Long inputTokens,
        Long outputTokens,
        Long durationMs,
        String errorMessage,
        boolean followUpAvailable,
        Instant createdAt) {
}
