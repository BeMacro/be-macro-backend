package com.bemacro.dora.domain.port.output;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.model.enums.DeploymentStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeploymentRepository {
    Deployment save(Deployment deployment);
    List<Deployment> saveAll(List<Deployment> deployments);
    Optional<Deployment> findById(UUID id);
    Optional<Deployment> findByAnalysisIdAndExternalId(UUID analysisId, String externalId);
    List<Deployment> findByAnalysisId(UUID analysisId);
    List<Deployment> findByAnalysisIdAndEnvironmentIn(UUID analysisId, List<String> environments);
    List<Deployment> findByAnalysisIdAndCompletedAtBetween(UUID analysisId, Instant start, Instant end);
    List<Deployment> findByAnalysisIdAndEnvironmentInAndCompletedAtBetween(
            UUID analysisId, List<String> environments, Instant start, Instant end);
    List<Deployment> findByAnalysisIdAndStatus(UUID analysisId, DeploymentStatus status);
    long countByAnalysisId(UUID analysisId);
    Optional<Deployment> findNextSuccessfulDeployment(UUID analysisId, String environment, Instant after);

    void deleteByDoraAnalysisId(UUID doraAnalysisId);
}
