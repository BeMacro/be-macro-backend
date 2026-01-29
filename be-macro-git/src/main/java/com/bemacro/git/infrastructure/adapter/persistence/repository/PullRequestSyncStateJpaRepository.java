package com.bemacro.git.infrastructure.adapter.persistence.repository;

import com.bemacro.git.infrastructure.adapter.persistence.entity.PullRequestSyncStateJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PullRequestSyncStateJpaRepository extends JpaRepository<PullRequestSyncStateJpaEntity, UUID> {

    Optional<PullRequestSyncStateJpaEntity> findByDevelopmentAnalysisId(UUID developmentAnalysisId);

    void deleteByDevelopmentAnalysisId(UUID developmentAnalysisId);
}
