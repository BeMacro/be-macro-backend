package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentJpaEntity;
import com.bemacro.dora.model.enums.DeploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeploymentJpaRepository extends JpaRepository<DeploymentJpaEntity, UUID> {

    Optional<DeploymentJpaEntity> findByDoraAnalysisIdAndExternalId(UUID doraAnalysisId, String externalId);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndExternalIdIn(UUID doraAnalysisId, Collection<String> externalIds);

    List<DeploymentJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndEnvironmentIn(UUID doraAnalysisId, List<String> environments);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndCompletedAtBetween(UUID doraAnalysisId, Instant start, Instant end);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndEnvironmentInAndCompletedAtBetween(
            UUID doraAnalysisId, List<String> environments, Instant start, Instant end);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndStatus(UUID doraAnalysisId, DeploymentStatus status);

    long countByDoraAnalysisId(UUID doraAnalysisId);

    Optional<DeploymentJpaEntity> findFirstByDoraAnalysisIdAndEnvironmentAndStatusAndCompletedAtAfterOrderByCompletedAtAsc(
            UUID doraAnalysisId,
            String environment,
            DeploymentStatus status,
            Instant after);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);
}
