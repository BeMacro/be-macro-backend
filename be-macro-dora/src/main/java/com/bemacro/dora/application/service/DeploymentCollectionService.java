package com.bemacro.dora.application.service;

import com.bemacro.dora.application.port.output.CicdIntegrationPort;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraAnalysisDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DeploymentSyncStateJpaRepository;
import com.bemacro.dora.model.enums.DeploymentStatus;
import com.bemacro.integration.core.presentation.model.cicd.DeploymentResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Collects deployments from CI/CD platforms and persists them.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DeploymentCollectionService {

    private final CicdIntegrationPort cicdIntegrationPort;
    private final DeploymentRepository deploymentRepository;
    private final DoraAnalysisRepository analysisRepository;
    private final DeploymentSyncStateJpaRepository syncStateRepository;
    private final DoraAnalysisDataAccessMapper analysisMapper;

    @Transactional
    public int collectDeployments(UUID analysisId) {
        DoraAnalysis analysis = analysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("DORA analysis not found: " + analysisId));

        // Get or create sync state
        var syncStateOpt = syncStateRepository.findByDoraAnalysisId(analysisId);
        Instant since = syncStateOpt
                .map(s -> s.getLastDeploymentAt())
                .orElse(null);

        log.info("Collecting deployments for analysis {} (since: {})", analysisId, since);

        // Mark sync state as running
        var syncStateJpa = syncStateOpt.orElse(
                com.bemacro.dora.infrastructure.adapter.persistence.entity.DeploymentSyncStateJpaEntity.builder()
                        .doraAnalysisId(analysisId)
                        .status("RUNNING")
                        .build()
        );
        syncStateJpa.setStatus("RUNNING");
        syncStateRepository.save(syncStateJpa);

        try {
            // Fetch from CI/CD platform
            List<DeploymentResponse> responses = cicdIntegrationPort.fetchDeployments(
                    analysis.getCicdDatasourceId(),
                    analysis.getProjectIdentifier(),
                    null, // all environments
                    since,
                    Instant.now()
            );

            int syncCount = 0;
            Instant latestDeploymentAt = since;

            for (DeploymentResponse response : responses) {
                // Upsert: check if deployment already exists
                var existing = deploymentRepository.findByAnalysisIdAndExternalId(analysisId, response.externalId());

                Deployment deployment = Deployment.builder()
                        .doraAnalysisId(analysisId)
                        .externalId(response.externalId())
                        .environment(response.environment() != null ? response.environment() : "unknown")
                        .status(mapStatus(response.status()))
                        .startedAt(response.startedAt())
                        .completedAt(response.completedAt())
                        .commitSha(response.commitSha())
                        .pipelineName(response.pipelineName())
                        .pipelineRunId(response.pipelineRunId())
                        .triggeredBy(response.triggeredBy())
                        .build();

                if (existing.isPresent()) {
                    deployment.setId(existing.get().getId());
                    deployment.setCreatedAt(existing.get().getCreatedAt());
                }

                deploymentRepository.save(deployment);
                syncCount++;

                if (response.completedAt() != null && (latestDeploymentAt == null || response.completedAt().isAfter(latestDeploymentAt))) {
                    latestDeploymentAt = response.completedAt();
                }
            }

            // Update sync state
            syncStateJpa.setStatus("IDLE");
            syncStateJpa.setLastSyncAt(Instant.now());
            syncStateJpa.setLastDeploymentAt(latestDeploymentAt);
            syncStateJpa.setLastSyncCount(syncCount);
            syncStateJpa.setLastError(null);
            syncStateRepository.save(syncStateJpa);

            // Update analysis total
            long total = deploymentRepository.countByAnalysisId(analysisId);
            analysis.setTotalDeployments(total);
            analysisRepository.save(analysis);

            log.info("Collected {} deployments for analysis {}", syncCount, analysisId);
            return syncCount;

        } catch (Exception e) {
            log.error("Failed to collect deployments for analysis {}", analysisId, e);
            syncStateJpa.setStatus("FAILED");
            syncStateJpa.setLastError(e.getMessage());
            syncStateRepository.save(syncStateJpa);
            throw e;
        }
    }

    private DeploymentStatus mapStatus(String status) {
        if (status == null) return DeploymentStatus.IN_PROGRESS;
        return switch (status.toLowerCase()) {
            case "success", "succeeded", "completed" -> DeploymentStatus.SUCCESS;
            case "failure", "failed", "error" -> DeploymentStatus.FAILURE;
            case "rollback", "rolled_back" -> DeploymentStatus.ROLLBACK;
            case "cancelled", "canceled", "aborted" -> DeploymentStatus.CANCELLED;
            default -> DeploymentStatus.IN_PROGRESS;
        };
    }
}
