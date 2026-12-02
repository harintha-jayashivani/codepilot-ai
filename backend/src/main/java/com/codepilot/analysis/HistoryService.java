package com.codepilot.analysis;

import com.codepilot.analysis.dto.ActivityResponse;
import com.codepilot.analysis.dto.AnalysisDetailResponse;
import com.codepilot.analysis.dto.AnalysisSummaryResponse;
import com.codepilot.common.AnalysisType;
import com.codepilot.common.Language;
import com.codepilot.common.PageResponse;
import com.codepilot.common.Severity;
import com.codepilot.exception.ApiException;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoryService {

    private final CodeAnalysisRepository repository;
    private final AnalysisFindingRepository findingRepository;
    private final AnalysisHistoryRepository historyRepository;
    private final AnalysisMapper mapper;
    private final ActivityService activity;

    public HistoryService(CodeAnalysisRepository repository, AnalysisFindingRepository findingRepository,
                          AnalysisHistoryRepository historyRepository, AnalysisMapper mapper, ActivityService activity) {
        this.repository = repository;
        this.findingRepository = findingRepository;
        this.historyRepository = historyRepository;
        this.mapper = mapper;
        this.activity = activity;
    }

    public record Filter(String query, AnalysisType type, Language language, LocalDate from, LocalDate to,
                         Long repositoryId) { }

    @Transactional(readOnly = true)
    public PageResponse<AnalysisSummaryResponse> search(Long userId, Filter filter, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        Page<CodeAnalysis> result = repository.findAll(spec(userId, filter),
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        List<Long> ids = result.getContent().stream().map(CodeAnalysis::getId).toList();
        Map<Long, Map<Severity, Long>> counts = new HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : findingRepository.severityCountsFor(ids)) {
                counts.computeIfAbsent((Long) row[0], k -> new EnumMap<>(Severity.class))
                        .put((Severity) row[1], (Long) row[2]);
            }
        }
        return PageResponse.of(result, a -> {
            Map<Severity, Long> c = counts.getOrDefault(a.getId(), new EnumMap<>(Severity.class));
            return new AnalysisSummaryResponse(a.getId(), a.getAnalysisType(), a.getLanguage(), a.getTitle(),
                    a.getFileName(), a.getStatus(), a.getQualityScore(),
                    c.values().stream().mapToLong(Long::longValue).sum(), c, a.getRepositoryId(), a.getCreatedAt());
        });
    }

    @Transactional(readOnly = true)
    public AnalysisDetailResponse get(Long userId, Long id) {
        return mapper.toDetail(repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Analysis")));
    }

    @Transactional
    public void delete(Long userId, Long id) {
        CodeAnalysis analysis = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("Analysis"));
        activity.record(userId, null, AnalysisHistory.EventType.DELETED, analysis.getAnalysisType(),
                "Deleted \"" + analysis.getTitle() + "\"");
        repository.delete(analysis);
    }

    @Transactional(readOnly = true)
    public List<ActivityResponse> recentActivity(Long userId, int limit) {
        return historyRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, Math.min(limit, 50)))
                .stream().map(ActivityResponse::from).toList();
    }

    static Specification<CodeAnalysis> spec(Long userId, Filter f) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("userId"), userId));
            if (f.type() != null) {
                predicates.add(cb.equal(root.get("analysisType"), f.type()));
            }
            if (f.language() != null) {
                predicates.add(cb.equal(root.get("language"), f.language()));
            }
            if (f.repositoryId() != null) {
                predicates.add(cb.equal(root.get("repositoryId"), f.repositoryId()));
            }
            if (f.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"),
                        f.from().atStartOfDay().toInstant(ZoneOffset.UTC)));
            }
            if (f.to() != null) {
                Instant end = f.to().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
                predicates.add(cb.lessThan(root.get("createdAt"), end));
            }
            if (f.query() != null && !f.query().isBlank()) {
                String like = "%" + escapeLike(f.query().trim().toLowerCase(Locale.ROOT)) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.get("fileName"), "")), like, '\\'),
                        cb.like(cb.lower(cb.coalesce(root.get("summary"), "")), like, '\\')));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
