package com.bemacro.dora.application.service;

import com.bemacro.dora.application.dto.CreateDoraAnalysisRequest;
import com.bemacro.dora.application.dto.UpdateDoraAnalysisRequest;
import com.bemacro.dora.application.port.output.DoraAnalysisDevelopmentLinkRepository;
import com.bemacro.dora.application.port.output.DoraEnvironmentConfigRepository;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraAnalysisDevelopmentLink;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.model.dto.DeploymentDto;
import com.bemacro.dora.model.dto.DoraMetricsSummaryDto;
import com.bemacro.dora.model.enums.DoraAnalysisStatus;
import com.bemacro.exception.BusinessException;
import com.bemacro.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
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
    private final DeploymentRepository deploymentRepository;
    private final DoraAnalysisDevelopmentLinkRepository linkRepository;
    private final DoraEnvironmentConfigRepository envConfigRepository;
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
        UUID analysisId = analysis.getId();

        // Create development analysis links
        if (CollectionUtils.isNotEmpty(request.developmentAnalysisIds())) {
            List<DoraAnalysisDevelopmentLink> links = request.developmentAnalysisIds().stream()
                    .map(devAnalysisId -> DoraAnalysisDevelopmentLink.builder()
                            .doraAnalysisId(analysisId)
                            .developmentAnalysisId(devAnalysisId)
                            .build())
                    .toList();
            linkRepository.saveAll(links);
        }

        // Create environment configs
        if (CollectionUtils.isNotEmpty(request.environments())) {
            List<DoraEnvironmentConfig> configs = request.environments().stream()
                    .map(envReq -> DoraEnvironmentConfig.builder()
                            .doraAnalysisId(analysisId)
                            .environmentName(envReq.environmentName())
                            .environmentType(envReq.environmentType())
                            .isProduction(envReq.isProduction())
                            .enabled(true)
                            .build())
                    .toList();
            envConfigRepository.saveAll(configs);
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
            if (CollectionUtils.isNotEmpty(request.developmentAnalysisIds())) {
                List<DoraAnalysisDevelopmentLink> links = request.developmentAnalysisIds().stream()
                        .map(devId -> DoraAnalysisDevelopmentLink.builder()
                                .doraAnalysisId(id)
                                .developmentAnalysisId(devId)
                                .build())
                        .toList();
                linkRepository.saveAll(links);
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
        } catch (RuntimeException e) {
            analysis.markFailed(org.apache.commons.lang3.StringUtils.defaultIfBlank(
                    e.getMessage(), e.getClass().getSimpleName() + " (see server logs for details)"));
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

        // Guards against duplicate concurrent syncs: a manual trigger racing the
        // scheduler (or two manual triggers in a row) could otherwise both pass the
        // scheduler's own status filter and run collectDeployments() in parallel with
        // no locking underneath, corrupting DeploymentSyncState.
        if (analysis.getStatus() == DoraAnalysisStatus.RUNNING) {
            log.info("DORA analysis {} sync already in progress, skipping duplicate trigger", analysisId);
            return;
        }

        analysis.markRunning();
        analysisRepository.save(analysis);

        try {
            deploymentCollectionService.collectDeployments(analysisId);
            metricsCalculationService.calculateMetrics(analysis);
            analysis.markFinished();
        } catch (RuntimeException e) {
            analysis.markFailed(org.apache.commons.lang3.StringUtils.defaultIfBlank(
                    e.getMessage(), e.getClass().getSimpleName() + " (see server logs for details)"));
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
        return envConfigRepository.findByDoraAnalysisId(analysisId);
    }

    @Transactional
    public void updateEnvironmentConfigs(UUID analysisId, List<DoraEnvironmentConfig> configs) {
        envConfigRepository.deleteByDoraAnalysisId(analysisId);
        configs.forEach(config -> config.setDoraAnalysisId(analysisId));
        envConfigRepository.saveAll(configs);
    }

    @Transactional(readOnly = true)
    public List<DeploymentDto> getDeployments(UUID analysisId) {
        return deploymentRepository.findByAnalysisId(analysisId).stream()
                .map(this::toDeploymentDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<DoraMetricsSummaryDto> getLatestMetrics(UUID analysisId) {
        return snapshotRepository.findLatestByAnalysisId(analysisId)
                .map(this::toSummaryDto);
    }

    @Transactional(readOnly = true)
    public List<DoraMetricsSummaryDto> getMetricsHistory(UUID analysisId, Instant startDate, Instant endDate) {
        Instant start = startDate != null ? startDate : Instant.now().minusSeconds(90L * 24 * 3600);
        Instant end = endDate != null ? endDate : Instant.now();
        return snapshotRepository.findByAnalysisIdAndPeriodBetween(analysisId, start, end).stream()
                .map(this::toSummaryDto)
                .toList();
    }

    private DeploymentDto toDeploymentDto(Deployment deployment) {
        return DeploymentDto.builder()
                .id(deployment.getId())
                .externalId(deployment.getExternalId())
                .environment(deployment.getEnvironment())
                .status(deployment.getStatus())
                .startedAt(deployment.getStartedAt())
                .completedAt(deployment.getCompletedAt())
                .commitSha(deployment.getCommitSha())
                .pipelineName(deployment.getPipelineName())
                .pipelineRunId(deployment.getPipelineRunId())
                .triggeredBy(deployment.getTriggeredBy())
                .build();
    }

    private DoraMetricsSummaryDto toSummaryDto(DoraMetricSnapshot snapshot) {
        return DoraMetricsSummaryDto.builder()
                .deploymentFrequencyPerDay(snapshot.getDeploymentFrequencyPerDay())
                .dfLevel(snapshot.getDfLevel())
                .leadTimeMedianMinutes(snapshot.getLeadTimeMedianMinutes())
                .ltLevel(snapshot.getLtLevel())
                .changeFailureRatePercent(snapshot.getChangeFailureRatePercent())
                .cfrLevel(snapshot.getCfrLevel())
                .recoveryTimeMedianMinutes(snapshot.getRecoveryTimeMedianMinutes())
                .fdrtLevel(snapshot.getFdrtLevel())
                .overallLevel(snapshot.getOverallLevel())
                .build();
    }
}
