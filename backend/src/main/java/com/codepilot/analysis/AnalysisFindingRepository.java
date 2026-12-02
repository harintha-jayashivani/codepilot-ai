package com.codepilot.analysis;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AnalysisFindingRepository extends JpaRepository<AnalysisFinding, Long> {

    @Query("select count(f) from AnalysisFinding f where f.analysis.userId = :userId")
    long countByUserId(@Param("userId") Long userId);

    @Query("select f.severity, count(f) from AnalysisFinding f where f.analysis.userId = :userId group by f.severity")
    List<Object[]> countBySeverity(@Param("userId") Long userId);

    @Query("select f.category, count(f) from AnalysisFinding f where f.analysis.userId = :userId group by f.category")
    List<Object[]> countByCategory(@Param("userId") Long userId);

    @Query("select f.source, count(f) from AnalysisFinding f where f.analysis.userId = :userId group by f.source")
    List<Object[]> countBySource(@Param("userId") Long userId);

    @Query("""
            select f.analysis.id, f.severity, count(f) from AnalysisFinding f
            where f.analysis.id in :analysisIds group by f.analysis.id, f.severity
            """)
    List<Object[]> severityCountsFor(@Param("analysisIds") List<Long> analysisIds);
}
