package com.codepilot.analysis;

import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingDraft;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Severity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "analysis_findings")
public class AnalysisFinding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id")
    private CodeAnalysis analysis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FindingSource source;

    @Column(name = "rule_id")
    private String ruleId;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FindingCategory category;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "line_start")
    private Integer lineStart;

    @Column(name = "line_end")
    private Integer lineEnd;

    private String explanation;
    private String recommendation;

    @Column(name = "suggested_code")
    private String suggestedCode;

    protected AnalysisFinding() {
    }

    public static AnalysisFinding from(FindingDraft d) {
        AnalysisFinding f = new AnalysisFinding();
        f.source = d.source();
        f.ruleId = d.ruleId();
        f.title = d.title();
        f.description = d.description();
        f.severity = d.severity();
        f.category = d.category();
        f.fileName = d.fileName();
        f.lineStart = d.lineStart();
        f.lineEnd = d.lineEnd();
        f.explanation = d.explanation();
        f.recommendation = d.recommendation();
        f.suggestedCode = d.suggestedCode();
        return f;
    }

    void setAnalysis(CodeAnalysis analysis) { this.analysis = analysis; }

    public Long getId() { return id; }
    public FindingSource getSource() { return source; }
    public String getRuleId() { return ruleId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Severity getSeverity() { return severity; }
    public FindingCategory getCategory() { return category; }
    public String getFileName() { return fileName; }
    public Integer getLineStart() { return lineStart; }
    public Integer getLineEnd() { return lineEnd; }
    public String getExplanation() { return explanation; }
    public String getRecommendation() { return recommendation; }
    public String getSuggestedCode() { return suggestedCode; }
}
