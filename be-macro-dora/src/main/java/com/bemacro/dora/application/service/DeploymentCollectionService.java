package com.bemacro.dora.application.service;

import com.bemacro.dora.application.port.output.CicdIntegrationPort;
import com.bemacro.dora.application.port.output.DeploymentSyncStateRepository;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DeploymentSyncState;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.model.enums.DeploymentStatus;
import com.bemacro.dora.presentation.dto.cicd.DeploymentResponse;
import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.datasource.application.port.output.DatasourceQueryPort;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class DeploymentCollectionService {

    private final Map<String, CicdIntegrationPort> cicdProviders;
    private final DatasourceQueryPort datasourceQueryPort;
    private final DeploymentRepository deploymentRepository;
    private final DoraAnalysisRepository analysisRepository;
    private final DeploymentSyncStateRepository syncStateRepository;
    private final DeploymentCollectionService self;

    public DeploymentCollectionService(
            Map<String, CicdIntegrationPort> cicdProviders,
            DatasourceQueryPort datasourceQueryPort,
            DeploymentRepository deploymentRepository,
            DoraAnalysisRepository analysisRepository,
            DeploymentSyncStateRepository syncStateRepository,
            @Lazy DeploymentCollectionService self) {
        this.cicdProviders = cicdProviders;
        this.datasourceQueryPort = datasourceQueryPort;
        this.deploymentRepository = deploymentRepository;
        this.analysisRepository = analysisRepository;
        this.syncStateRepository = syncStateRepository;
        this.self = self;
    }

    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    public int collectDeployments(UUID analysisId) {
        DoraAnalysis analysis = Assert.requirePresent(
                analysisRepository.findById(analysisId),
                ErrorCode.NOT_FOUND,
                "error.doraAnalysisNotFound",
                analysisId);

        var syncStateOpt = syncStateRepository.findByDoraAnalysisId(analysisId);
        Instant since = syncStateOpt
                .map(DeploymentSyncState::getLastDeploymentAt)
                .orElse(null);

        log.info("Collecting deployments for analysis {} (since: {})", analysisId, since);

        var syncState = syncStateOpt.orElse(
                DeploymentSyncState.builder()
                        .doraAnalysisId(analysisId)
                        .status("RUNNING")
                        .build()
        );
        syncState.setStatus("RUNNING");
        syncStateRepository.save(syncState);

        try {
            UUID cicdDatasourceId = analysis.getCicdDatasourceId();
            String platformKey = analysis.getCicdPlatform().name().toLowerCase();
            CicdIntegrationPort provider = cicdProviders.get(platformKey);
            Assert.notNull(provider, ErrorCode.NOT_FOUND, "error.cicdProviderNotFound", platformKey);

            String token = datasourceQueryPort.getToken(cicdDatasourceId);
            String url = datasourceQueryPort.getUrl(cicdDatasourceId);

            List<DeploymentResponse> responses = provider.fetchDeployments(
                    token, url,
                    analysis.getProjectIdentifier(),
                    null,
                    since,
                    Instant.now()
            );

            int syncCount = 0;
            Instant latestDeploymentAt = since;

            // Batch-fetch existing deployments instead of one query per response
            List<String> externalIds = responses.stream().map(DeploymentResponse::externalId).toList();
            Map<String, Deployment> existingByExternalId = deploymentRepository
                    .findByAnalysisIdAndExternalIdIn(analysisId, externalIds).stream()
                    .collect(java.util.stream.Collectors.toMap(Deployment::getExternalId, java.util.function.Function.identity()));

            List<Deployment> toSave = new java.util.ArrayList<>();
            for (DeploymentResponse response : responses) {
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

                Deployment existing = existingByExternalId.get(response.externalId());
                if (existing != null) {
                    deployment.setId(existing.getId());
                    deployment.setCreatedAt(existing.getCreatedAt());
                }

                toSave.add(deployment);
                syncCount++;

                if (response.completedAt() != null && (latestDeploymentAt == null || response.completedAt().isAfter(latestDeploymentAt))) {
                    latestDeploymentAt = response.completedAt();
                }
            }
            deploymentRepository.saveAll(toSave);

            syncState.setStatus("IDLE");
            syncState.setLastSyncAt(Instant.now());
            syncState.setLastDeploymentAt(latestDeploymentAt);
            syncState.setLastSyncCount(syncCount);
            syncState.setLastError(null);
            syncStateRepository.save(syncState);

            long total = deploymentRepository.countByAnalysisId(analysisId);
            analysis.setTotalDeployments(total);
            analysisRepository.save(analysis);

            log.info("Collected {} deployments for analysis {}", syncCount, analysisId);
            return syncCount;

        } catch (RuntimeException e) {
            log.error("Failed to collect deployments for analysis {}", analysisId, e);
            self.markSyncFailed(analysisId, e.getMessage());
            throw e;
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markSyncFailed(UUID analysisId, String errorMessage) {
        try {
            var syncStateOpt = syncStateRepository.findByDoraAnalysisId(analysisId);
            if (syncStateOpt.isPresent()) {
                var syncState = syncStateOpt.get();
                syncState.setStatus("FAILED");
                syncState.setLastError(errorMessage != null ? errorMessage : "Unknown error");
                syncStateRepository.save(syncState);
                log.info("Marked deployment sync state as FAILED for analysis {}", analysisId);
            }
        } catch (RuntimeException ex) {
            log.error("Failed to mark sync state as FAILED for analysis {}", analysisId, ex);
        }
    }

    private DeploymentStatus mapStatus(String status) {
        if (status == null) return DeploymentStatus.IN_PROGRESS;
        return switch (status.toLowerCase()) {
            case "success", "succeeded", "completed" -> DeploymentStatus.SUCCESS;
            case "failure", "failed", "error" -> DeploymentStatus.FAILURE;
            case "rollback", "rolled_back" -> DeploymentStatus.ROLLBACK;
            case "cancelled", "canceled", "aborted" -> DeploymentStatus.CANCELLED;
            default -> {
                log.warn("Unknown CI/CD deployment status '{}', defaulting to IN_PROGRESS", status);
                yield DeploymentStatus.IN_PROGRESS;
            }
        };
    }
}