package com.bemacro.dora.infrastructure.adapter.persistence.repository;

import com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentJpaEntity;
import com.bemacro.dora.model.enums.DeploymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DeploymentJpaRepository extends JpaRepository<DeploymentJpaEntity, UUID> {

    Optional<DeploymentJpaEntity> findByDoraAnalysisIdAndExternalId(UUID doraAnalysisId, String externalId);

    List<DeploymentJpaEntity> findByDoraAnalysisId(UUID doraAnalysisId);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndEnvironmentIn(UUID doraAnalysisId, List<String> environments);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndCompletedAtBetween(UUID doraAnalysisId, Instant start, Instant end);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndEnvironmentInAndCompletedAtBetween(
            UUID doraAnalysisId, List<String> environments, Instant start, Instant end);

    List<DeploymentJpaEntity> findByDoraAnalysisIdAndStatus(UUID doraAnalysisId, DeploymentStatus status);

    long countByDoraAnalysisId(UUID doraAnalysisId);

    @Query("SELECT d FROM DeploymentJpaEntity d WHERE d.doraAnalysisId = :analysisId " +
           "AND d.environment = :environment AND d.status = 'SUCCESS' " +
           "AND d.completedAt > :after ORDER BY d.completedAt ASC LIMIT 1")
    Optional<DeploymentJpaEntity> findNextSuccessfulDeployment(
            @Param("analysisId") UUID analysisId,
            @Param("environment") String environment,
            @Param("after") Instant after);
}
