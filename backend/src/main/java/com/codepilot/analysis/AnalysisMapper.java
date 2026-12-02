package com.codepilot.analysis;

import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.FindingResponse;
import com.codepilot.analysis.dto.GeneratedTestResponse;
import com.codepilot.analysis.dto.MessageResponse;
import com.codepilot.common.AnalysisType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class AnalysisMapper {

    private final ObjectMapper mapper;

    public AnalysisMapper(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public AnalysisDetailResponse toDetail(CodeAnalysis a) {
        return new AnalysisDetailResponse(
                a.getId(), a.getAnalysisType(), a.getLanguage(), a.getTitle(), a.getFileName(), a.getSourceCode(),
                a.getLineCount(), a.getStatus(), a.getSummary(), a.getQualityScore(), readJson(a.getResultJson()),
                a.getFindings().stream().map(FindingResponse::from).toList(),
                a.getTests().stream().map(GeneratedTestResponse::from).toList(),
                a.getMessages().stream().map(MessageResponse::from).toList(),
                a.getRepositoryId(), a.getAiProvider(), a.getAiModel(), a.getInputTokens(), a.getOutputTokens(),
                a.getDurationMs(), a.getErrorMessage(),
                a.getSourceCode() != null && a.getAnalysisType() != AnalysisType.REPOSITORY,
                a.getCreatedAt());
    }

    public String writeJson(Object value) {
        try {
            return mapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Could not serialise analysis result", ex);
        }
    }

    private JsonNode readJson(String json) {
        if (json == null) {
            return null;
        }
        try {
            return mapper.readTree(json);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }
}
