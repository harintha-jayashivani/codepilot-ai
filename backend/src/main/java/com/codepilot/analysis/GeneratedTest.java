package com.codepilot.analysis;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "generated_tests")
public class GeneratedTest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "analysis_id")
    private CodeAnalysis analysis;

    @Column(nullable = false)
    private String framework;

    @Column(name = "test_name", nullable = false)
    private String testName;

    @Column(name = "test_type", nullable = false)
    private String testType;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private String code;

    private String explanation;

    @Column(nullable = false)
    private int position;

    protected GeneratedTest() {
    }

    public GeneratedTest(String framework, String testName, String testType, String description, String code,
                         String explanation, int position) {
        this.framework = framework;
        this.testName = testName;
        this.testType = testType;
        this.description = description;
        this.code = code;
        this.explanation = explanation;
        this.position = position;
    }

    void setAnalysis(CodeAnalysis analysis) { this.analysis = analysis; }

    public Long getId() { return id; }
    public String getFramework() { return framework; }
    public String getTestName() { return testName; }
    public String getTestType() { return testType; }
    public String getDescription() { return description; }
    public String getCode() { return code; }
    public String getExplanation() { return explanation; }
    public int getPosition() { return position; }
}
