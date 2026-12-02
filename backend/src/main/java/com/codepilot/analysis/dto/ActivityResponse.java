package com.codepilot.analysis.dto;

import com.codepilot.analysis.AnalysisHistory;
import com.codepilot.common.AnalysisType;
import java.time.Instant;

public record ActivityResponse(Long id, Long analysisId, String eventType, AnalysisType analysisType,
                               String description, Instant createdAt) {

    public static ActivityResponse from(AnalysisHistory h) {
        return new ActivityResponse(h.getId(), h.getAnalysisId(), h.getEventType().name(), h.getAnalysisType(),
                h.getDescription(), h.getCreatedAt());
    }
}
