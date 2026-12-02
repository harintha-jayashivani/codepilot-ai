package com.codepilot.analysis;

import com.codepilot.common.AnalysisType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

/** Activity log entry. Survives deletion of the related analysis (analysis_id is set to null). */
@Entity
@Table(name = "analysis_history")
public class AnalysisHistory {

    public enum EventType { CREATED, FOLLOW_UP, DELETED, REPO_ANALYZED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "analysis_id")
    private Long analysisId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type")
    private AnalysisType analysisType;

    @Column(nullable = false)
    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AnalysisHistory() {
    }

    public AnalysisHistory(Long userId, Long analysisId, EventType eventType, AnalysisType analysisType,
                           String description) {
        this.userId = userId;
        this.analysisId = analysisId;
        this.eventType = eventType;
        this.analysisType = analysisType;
        this.description = description.length() > 500 ? description.substring(0, 500) : description;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getAnalysisId() { return analysisId; }
    public EventType getEventType() { return eventType; }
    public AnalysisType getAnalysisType() { return analysisType; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
}
