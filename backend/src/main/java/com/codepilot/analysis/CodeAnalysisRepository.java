package com.codepilot.analysis;

import com.codepilot.common.AnalysisType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CodeAnalysisRepository extends JpaRepository<CodeAnalysis, Long>, JpaSpecificationExecutor<CodeAnalysis> {

    /** All reads are scoped by owner to prevent insecure direct object references. */
    Optional<CodeAnalysis> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    long countByUserIdAndAnalysisType(Long userId, AnalysisType type);

    @Query("select a.analysisType, count(a) from CodeAnalysis a where a.userId = :userId group by a.analysisType")
    List<Object[]> countByType(@Param("userId") Long userId);

    @Query("select a.language, count(a) from CodeAnalysis a where a.userId = :userId group by a.language")
    List<Object[]> countByLanguage(@Param("userId") Long userId);

    @Query("select avg(a.qualityScore) from CodeAnalysis a where a.userId = :userId and a.qualityScore is not null")
    Double averageQualityScore(@Param("userId") Long userId);

    @Query(value = """
            select cast(date_trunc('day', a.created_at at time zone 'UTC') as date) as day,
                   count(*) as analyses,
                   avg(a.quality_score) as avg_score,
                   coalesce(sum(fc.cnt), 0) as findings
            from code_analyses a
            left join (select analysis_id, count(*) as cnt from analysis_findings group by analysis_id) fc
                   on fc.analysis_id = a.id
            where a.user_id = :userId and a.created_at >= :since
            group by day
            order by day
            """, nativeQuery = true)
    List<Object[]> dailyTrend(@Param("userId") Long userId, @Param("since") Instant since);

    @Query("""
            select a.repositoryId, count(a), max(a.createdAt) from CodeAnalysis a
            where a.userId = :userId and a.repositoryId is not null
            group by a.repositoryId order by count(a) desc
            """)
    List<Object[]> countByRepository(@Param("userId") Long userId);
}
