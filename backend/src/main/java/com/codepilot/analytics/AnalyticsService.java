package com.codepilot.analytics;

import com.codepilot.analysis.AnalysisFindingRepository;
import com.codepilot.analysis.CodeAnalysisRepository;
import com.codepilot.analysis.HistoryService;
import com.codepilot.analytics.dto.AnalyticsResponse;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.FindingCategory;
import com.codepilot.common.FindingSource;
import com.codepilot.common.Language;
import com.codepilot.common.Severity;
import com.codepilot.github.GitRepository;
import com.codepilot.github.GitRepositoryRepository;
import java.sql.Date;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aggregates exclusively from persisted analyses of the current user. No synthetic data.
 */
@Service
public class AnalyticsService {

    private final CodeAnalysisRepository analyses;
    private final AnalysisFindingRepository findings;
    private final GitRepositoryRepository repositories;
    private final HistoryService historyService;
    private final Clock clock;

    public AnalyticsService(CodeAnalysisRepository analyses, AnalysisFindingRepository findings,
                            GitRepositoryRepository repositories, HistoryService historyService, Clock clock) {
        this.analyses = analyses;
        this.findings = findings;
        this.repositories = repositories;
        this.historyService = historyService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponse overview(Long userId, int days) {
        int window = Math.min(Math.max(days, 7), 365);
        Double avg = analyses.averageQualityScore(userId);
        return new AnalyticsResponse(
                analyses.countByUserId(userId),
                findings.countByUserId(userId),
                avg == null ? null : Math.round(avg * 10) / 10.0,
                repositories.countByUserId(userId),
                analyses.countByUserIdAndAnalysisType(userId, AnalysisType.REPOSITORY),
                complete(findings.countBySeverity(userId), Severity.values()),
                complete(findings.countByCategory(userId), FindingCategory.values()),
                complete(findings.countBySource(userId), FindingSource.values()),
                complete(analyses.countByLanguage(userId), Language.values()),
                complete(analyses.countByType(userId), AnalysisType.values()),
                trend(userId, window),
                topRepositories(userId),
                historyService.recentActivity(userId, 10));
    }

    private List<AnalyticsResponse.DailyPoint> trend(Long userId, int days) {
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate first = today.minusDays(days - 1L);
        Instant since = first.atStartOfDay().toInstant(ZoneOffset.UTC);
        Map<LocalDate, Object[]> rows = new HashMap<>();
        for (Object[] row : analyses.dailyTrend(userId, since)) {
            rows.put(toLocalDate(row[0]), row);
        }
        List<AnalyticsResponse.DailyPoint> points = new ArrayList<>();
        for (LocalDate d = first; !d.isAfter(today); d = d.plusDays(1)) {
            Object[] row = rows.get(d);
            if (row == null) {
                points.add(new AnalyticsResponse.DailyPoint(d, 0, 0, null));
            } else {
                Double score = row[2] == null ? null : Math.round(((Number) row[2]).doubleValue() * 10) / 10.0;
                points.add(new AnalyticsResponse.DailyPoint(d, ((Number) row[1]).longValue(),
                        ((Number) row[3]).longValue(), score));
            }
        }
        return points;
    }

    private List<AnalyticsResponse.RepositoryStat> topRepositories(Long userId) {
        Map<Long, GitRepository> repos = repositories.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .collect(Collectors.toMap(GitRepository::getId, Function.identity()));
        return analyses.countByRepository(userId).stream()
                .filter(row -> repos.containsKey((Long) row[0]))
                .limit(5)
                .map(row -> new AnalyticsResponse.RepositoryStat((Long) row[0], repos.get((Long) row[0]).getFullName(),
                        (Long) row[1], (Instant) row[2]))
                .toList();
    }

    private static LocalDate toLocalDate(Object value) {
        if (value instanceof LocalDate ld) {
            return ld;
        }
        if (value instanceof Date d) {
            return d.toLocalDate();
        }
        return LocalDate.parse(value.toString().substring(0, 10));
    }

    /** Returns counts for every enum constant (zero-filled) in declaration order. */
    private static <E extends Enum<E>> Map<String, Long> complete(List<Object[]> rows, E[] values) {
        Map<String, Long> map = new LinkedHashMap<>();
        for (E v : values) {
            map.put(v.name(), 0L);
        }
        for (Object[] row : rows) {
            map.put(((Enum<?>) row[0]).name(), ((Number) row[1]).longValue());
        }
        return map;
    }
}
