package com.codepilot.analysis.dto;

import com.codepilot.analysis.AnalysisMessage;
import java.time.Instant;

public record MessageResponse(Long id, String role, String content, Instant createdAt) {

    public static MessageResponse from(AnalysisMessage m) {
        return new MessageResponse(m.getId(), m.getRole().name(), m.getContent(), m.getCreatedAt());
    }
}
