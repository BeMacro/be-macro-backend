package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PullRequestSyncStateJpaRepository extends JpaRepository<PullRequestSyncStateJpaEntity, UUID> {

    Optional<PullRequestSyncStateJpaEntity> findByDevelopmentAnalysisId(UUID developmentAnalysisId);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
