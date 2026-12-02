package com.codepilot.analysis;

import com.codepilot.common.AnalysisType;
import com.codepilot.common.Language;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "code_analyses")
public class CodeAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "repository_id")
    private Long repositoryId;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type", nullable = false)
    private AnalysisType analysisType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Language language;

    @Column(nullable = false)
    private String title;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "source_code")
    private String sourceCode;

    @Column(name = "source_hash", nullable = false)
    private String sourceHash;

    @Column(name = "line_count", nullable = false)
    private int lineCount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AnalysisStatus status;

    private String summary;

    @Column(name = "quality_score")
    private Integer qualityScore;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "result_json", columnDefinition = "jsonb")
    private String resultJson;

    @Column(name = "ai_provider")
    private String aiProvider;

    @Column(name = "ai_model")
    private String aiModel;

    @Column(name = "input_tokens")
    private Long inputTokens;

    @Column(name = "output_tokens")
    private Long outputTokens;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<AnalysisFinding> findings = new ArrayList<>();

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<GeneratedTest> tests = new ArrayList<>();

    @OneToMany(mappedBy = "analysis", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC, id ASC")
    private List<AnalysisMessage> messages = new ArrayList<>();

    protected CodeAnalysis() {
    }

    public CodeAnalysis(Long userId, AnalysisType analysisType, Language language, String title) {
        this.userId = userId;
        this.analysisType = analysisType;
        this.language = language;
        this.title = title;
    }

    @PrePersist
    void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public void addFinding(AnalysisFinding finding) {
        finding.setAnalysis(this);
        findings.add(finding);
    }

    public void addTest(GeneratedTest test) {
        test.setAnalysis(this);
        tests.add(test);
    }

    public void addMessage(AnalysisMessage message) {
        message.setAnalysis(this);
        messages.add(message);
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getRepositoryId() { return repositoryId; }
    public AnalysisType getAnalysisType() { return analysisType; }
    public Language getLanguage() { return language; }
    public String getTitle() { return title; }
    public String getFileName() { return fileName; }
    public String getSourceCode() { return sourceCode; }
    public String getSourceHash() { return sourceHash; }
    public int getLineCount() { return lineCount; }
    public AnalysisStatus getStatus() { return status; }
    public String getSummary() { return summary; }
    public Integer getQualityScore() { return qualityScore; }
    public String getResultJson() { return resultJson; }
    public String getAiProvider() { return aiProvider; }
    public String getAiModel() { return aiModel; }
    public Long getInputTokens() { return inputTokens; }
    public Long getOutputTokens() { return outputTokens; }
    public Long getDurationMs() { return durationMs; }
    public String getErrorMessage() { return errorMessage; }
    public Instant getCreatedAt() { return createdAt; }
    public List<AnalysisFinding> getFindings() { return findings; }
    public List<GeneratedTest> getTests() { return tests; }
    public List<AnalysisMessage> getMessages() { return messages; }

    public void setRepositoryId(Long repositoryId) { this.repositoryId = repositoryId; }
    public void setFileName(String fileName) { this.fileName = fileName; }
    public void setSourceCode(String sourceCode) { this.sourceCode = sourceCode; }
    public void setSourceHash(String sourceHash) { this.sourceHash = sourceHash; }
    public void setLineCount(int lineCount) { this.lineCount = lineCount; }
    public void setStatus(AnalysisStatus status) { this.status = status; }
    public void setSummary(String summary) { this.summary = summary; }
    public void setQualityScore(Integer qualityScore) { this.qualityScore = qualityScore; }
    public void setResultJson(String resultJson) { this.resultJson = resultJson; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public void setDurationMs(Long durationMs) { this.durationMs = durationMs; }

    public void setAiUsage(String provider, String model, long input, long output) {
        this.aiProvider = provider;
        this.aiModel = model;
        this.inputTokens = (this.inputTokens == null ? 0 : this.inputTokens) + input;
        this.outputTokens = (this.outputTokens == null ? 0 : this.outputTokens) + output;
    }
}
