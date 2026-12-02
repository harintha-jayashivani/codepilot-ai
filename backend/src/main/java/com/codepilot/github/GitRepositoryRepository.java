package com.codepilot.github;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GitRepositoryRepository extends JpaRepository<GitRepository, Long> {

    List<GitRepository> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<GitRepository> findByIdAndUserId(Long id, Long userId);

    Optional<GitRepository> findByUserIdAndGithubId(Long userId, Long githubId);

    long countByUserId(Long userId);
}
