package com.codepilot.github;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConnectedAccountRepository extends JpaRepository<ConnectedAccount, Long> {

    Optional<ConnectedAccount> findByUserIdAndProvider(Long userId, String provider);
}
