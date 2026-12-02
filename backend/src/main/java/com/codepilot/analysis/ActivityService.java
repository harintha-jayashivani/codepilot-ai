package com.codepilot.analysis;

import com.codepilot.common.AnalysisType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityService {

    private final AnalysisHistoryRepository repository;

    public ActivityService(AnalysisHistoryRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long userId, Long analysisId, AnalysisHistory.EventType type, AnalysisType analysisType,
                       String description) {
        repository.save(new AnalysisHistory(userId, analysisId, type, analysisType, description));
    }
}
