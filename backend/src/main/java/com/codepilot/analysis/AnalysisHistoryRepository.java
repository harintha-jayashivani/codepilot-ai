package com.codepilot.analysis;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnalysisHistoryRepository extends JpaRepository<AnalysisHistory, Long> {

    List<AnalysisHistory> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);
}
