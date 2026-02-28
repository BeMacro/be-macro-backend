package com.bemacro.dora.application.service;

import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraAnalysisDevelopmentLinkJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.mapper.DoraAnalysisDataAccessMapper;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DeploymentJpaRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraAnalysisDevelopmentLinkJpaRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import com.bemacro.dora.infrastructure.adapter.web.dto.CreateDoraAnalysisRequest;
import com.bemacro.dora.infrastructure.adapter.web.dto.UpdateDoraAnalysisRequest;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Main service for DORA Analysis CRUD and orchestration.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoraAnalysisService {

    private final DoraAnalysisRepository analysisRepository;
    private final DoraMetricSnapshotRepository snapshotRepository;
    private final DeploymentJpaRepository deploymentRepository;
    private final DoraAnalysisDevelopmentLinkJpaRepository linkRepository;
    private final DoraEnvironmentConfigJpaRepository envConfigRepository;
    private final DoraAnalysisDataAccessMapper mapper;
    private final DeploymentCollectionService deploymentCollectionService;
    private final DoraMetricsCalculationService metricsCalculationService;

    @Transactional
    public DoraAnalysis create(CreateDoraAnalysisRequest request) {
        DoraAnalysis analysis = DoraAnalysis.builder()
                .cicdDatasourceId(request.cicdDatasourceId())
                .name(request.name())
                .description(request.description())
                .cicdPlatform(request.cicdPlatform())
                .projectIdentifier(request.projectIdentifier())
                .status(DoraAnalysisStatus.PENDING)
                .schedulerEnabled(true)
                .fetchIntervalMinutes(request.fetchIntervalMinutes() != null ? request.fetchIntervalMinutes() : 60)
                .nextSyncAt(Instant.now())
                .totalDeployments(0L)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        analysis = analysisRepository.save(analysis);

        // Create development analysis links
        if (request.developmentAnalysisIds() != null) {
            for (UUID devAnalysisId : request.developmentAnalysisIds()) {
                linkRepository.save(DoraAnalysisDevelopmentLinkJpaEntity.builder()
                        .doraAnalysisId(analysis.getId())
                        .developmentAnalysisId(devAnalysisId)
                        .build());
            }
        }

        // Create environment configs
        if (request.environments() != null) {
            for (var envReq : request.environments()) {
                envConfigRepository.save(DoraEnvironmentConfigJpaEntity.builder()
                        .doraAnalysisId(analysis.getId())
                        .environmentName(envReq.environmentName())
                        .environmentType(envReq.environmentType())
                        .isProduction(envReq.isProduction())
                        .enabled(true)
                        .build());
            }
        }

        log.info("Created DORA analysis: {} ({})", analysis.getName(), analysis.getId());
        return analysis;
    }

    public DoraAnalysis getById(UUID id) {
        return analysisRepository.findById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "DORA analysis not found: " + id));
    }

    public List<DoraAnalysis> getAll() {
        return analysisRepository.findAll();
    }

    @Transactional
    public DoraAnalysis update(UUID id, UpdateDoraAnalysisRequest request) {
        DoraAnalysis analysis = getById(id);

        if (request.name() != null) analysis.setName(request.name());
        if (request.description() != null) analysis.setDescription(request.description());
        if (request.projectIdentifier() != null) analysis.setProjectIdentifier(request.projectIdentifier());
        if (request.fetchIntervalMinutes() != null) analysis.setFetchIntervalMinutes(request.fetchIntervalMinutes());
        analysis.setUpdatedAt(Instant.now());

        // Update dev analysis links if provided
        if (request.developmentAnalysisIds() != null) {
            linkRepository.deleteByDoraAnalysisId(id);
            for (UUID devId : request.developmentAnalysisIds()) {
                linkRepository.save(DoraAnalysisDevelopmentLinkJpaEntity.builder()
                        .doraAnalysisId(id)
                        .developmentAnalysisId(devId)
                        .build());
            }
        }

        return analysisRepository.save(analysis);
    }

    @Transactional
    public DoraAnalysis resetAnalysis(UUID id) {
        log.info("Hard-resetting DORA analysis: {}", id);

        DoraAnalysis analysis = getById(id);

        // Clear accumulated data (preserve env configs and dev analysis links)
        snapshotRepository.deleteByAnalysisId(id);
        deploymentRepository.deleteByDoraAnalysisId(id);

        // Reset entity state and set to RUNNING for auto-sync
        analysis.setStatus(DoraAnalysisStatus.RUNNING);
        analysis.setLastSyncAt(null);
        analysis.setLastError(null);
        analysis.setTotalDeployments(0L);
        analysis.setNextSyncAt(null);
        analysis.setUpdatedAt(Instant.now());

        analysisRepository.save(analysis);
        log.info("Hard-reset complete for DORA analysis: {}, triggering sync", id);

        // Auto-trigger sync after reset
        try {
            deploymentCollectionService.collectDeployments(id);
            metricsCalculationService.calculateMetrics(analysis);
            analysis.markFinished();
        } catch (Exception e) {
            analysis.markFailed(e.getMessage());
            log.error("Sync after reset failed for DORA analysis {}", id, e);
        }
        return analysisRepository.save(analysis);
    }

    @Transactional
    public void delete(UUID id) {
        snapshotRepository.deleteByAnalysisId(id);
        linkRepository.deleteByDoraAnalysisId(id);
        envConfigRepository.deleteByDoraAnalysisId(id);
        analysisRepository.deleteById(id);
        log.info("Deleted DORA analysis: {}", id);
    }

    @Transactional
    public void triggerSync(UUID analysisId) {
        DoraAnalysis analysis = getById(analysisId);
        analysis.markRunning();
        analysisRepository.save(analysis);

        try {
            deploymentCollectionService.collectDeployments(analysisId);
            metricsCalculationService.calculateMetrics(analysis);
            analysis.markFinished();
        } catch (Exception e) {
            analysis.markFailed(e.getMessage());
            log.error("Sync failed for DORA analysis {}", analysisId, e);
        }
        analysisRepository.save(analysis);
    }

    @Transactional
    public void recalculateMetrics(UUID analysisId) {
        DoraAnalysis analysis = getById(analysisId);
        metricsCalculationService.calculateMetrics(analysis);
    }

    @Transactional
    public void pause(UUID analysisId) {
        DoraAnalysis analysis = getById(analysisId);
        analysis.pause();
        analysisRepository.save(analysis);
    }

    @Transactional
    public void resume(UUID analysisId) {
        DoraAnalysis analysis = getById(analysisId);
        analysis.resume();
        analysisRepository.save(analysis);
    }

    public List<DoraEnvironmentConfig> getEnvironmentConfigs(UUID analysisId) {
        return envConfigRepository.findByDoraAnalysisId(analysisId).stream()
                .map(mapper::toEnvConfigDomain)
                .toList();
    }

    @Transactional
    public void updateEnvironmentConfigs(UUID analysisId, List<DoraEnvironmentConfig> configs) {
        envConfigRepository.deleteByDoraAnalysisId(analysisId);
        for (DoraEnvironmentConfig config : configs) {
            config.setDoraAnalysisId(analysisId);
            envConfigRepository.save(mapper.toEnvConfigJpaEntity(config));
        }
    }
}
