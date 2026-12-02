package com.codepilot.analytics.dto;

import com.codepilot.analysis.dto.ActivityResponse;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record AnalyticsResponse(
        long totalAnalyses,
        long totalFindings,
        Double averageQualityScore,
        long repositoriesTracked,
        long repositoryAnalyses,
        Map<String, Long> findingsBySeverity,
        Map<String, Long> findingsByCategory,
        Map<String, Long> findingsBySource,
        Map<String, Long> analysesByLanguage,
        Map<String, Long> analysesByType,
        List<DailyPoint> trend,
        List<RepositoryStat> topRepositories,
        List<ActivityResponse> recentActivity) {

    public record DailyPoint(LocalDate date, long analyses, long findings, Double averageScore) { }

    public record RepositoryStat(Long repositoryId, String fullName, long analyses, Instant lastAnalyzedAt) { }
}
