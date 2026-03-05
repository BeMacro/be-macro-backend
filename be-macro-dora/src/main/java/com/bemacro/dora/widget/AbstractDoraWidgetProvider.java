package com.bemacro.dora.widget;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.entity.DoraEnvironmentConfigJpaEntity;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import com.bemacro.widget.domain.WidgetMetadata;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Abstract base class for DORA-related widget providers.
 * Extends BaseWidgetProvider for common utilities and adds DORA-specific
 * data access helpers for analyses, deployments, snapshots, and environments.
 */
@Slf4j
public abstract class AbstractDoraWidgetProvider<T extends WidgetData>
        extends BaseWidgetProvider<T, DoraWidgetRequest> {

    protected final DoraAnalysisRepository doraAnalysisRepository;
    protected final DeploymentRepository deploymentRepository;
    protected final DoraMetricSnapshotRepository snapshotRepository;
    protected final DoraEnvironmentConfigJpaRepository environmentConfigRepository;

    protected AbstractDoraWidgetProvider(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigJpaRepository environmentConfigRepository) {
        this.doraAnalysisRepository = doraAnalysisRepository;
        this.deploymentRepository = deploymentRepository;
        this.snapshotRepository = snapshotRepository;
        this.environmentConfigRepository = environmentConfigRepository;
    }

    @Override
    public Class<DoraWidgetRequest> getRequestClass() {
        return DoraWidgetRequest.class;
    }

    @Override
    public WidgetMetadata getMetadata() {
        DoraWidgetType type = (DoraWidgetType) getType();
        return WidgetMetadata.builder()
                .type(type.getFullType())
                .title(type.getTitle())
                .description(type.getDescription())
                .build();
    }

    // ==================== DORA Helper Methods ====================

    /**
     * Fetches the DoraAnalysis entity by analysisId from the request.
     */
    protected DoraAnalysis getAnalysis(UUID analysisId) {
        return doraAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new IllegalArgumentException("DORA Analysis not found: " + analysisId));
    }

    /**
     * Fetches production deployments for an analysis within the given time range.
     * If the request specifies an environment filter, only that environment is used.
     * Otherwise, all production environments are included.
     */
    protected List<Deployment> getProductionDeployments(UUID analysisId, Instant start, Instant end) {
        List<String> prodEnvs = getProductionEnvironments(analysisId);
        if (prodEnvs.isEmpty()) {
            log.warn("No production environments configured for analysis {}", analysisId);
            return List.of();
        }
        return deploymentRepository.findByAnalysisIdAndEnvironmentInAndCompletedAtBetween(
                analysisId, prodEnvs, start, end);
    }

    /**
     * Fetches production deployments filtered by a specific environment, if provided.
     */
    protected List<Deployment> getProductionDeployments(DoraWidgetRequest request, Instant start, Instant end) {
        UUID analysisId = request.getAnalysisId();
        if (request.getEnvironment() != null && !request.getEnvironment().isBlank()) {
            return deploymentRepository.findByAnalysisIdAndEnvironmentInAndCompletedAtBetween(
                    analysisId, List.of(request.getEnvironment()), start, end);
        }
        return getProductionDeployments(analysisId, start, end);
    }

    /**
     * Fetches all deployments for an analysis (unfiltered by environment).
     */
    protected List<Deployment> getAllDeployments(UUID analysisId, Instant start, Instant end) {
        return deploymentRepository.findByAnalysisIdAndCompletedAtBetween(analysisId, start, end);
    }

    /**
     * Gets the latest metric snapshot for an analysis.
     */
    protected Optional<DoraMetricSnapshot> getLatestSnapshot(UUID analysisId) {
        return snapshotRepository.findLatestByAnalysisId(analysisId);
    }

    /**
     * Gets all metric snapshots within a date range.
     */
    protected List<DoraMetricSnapshot> getSnapshots(UUID analysisId, Instant start, Instant end) {
        return snapshotRepository.findByAnalysisIdAndPeriodBetween(analysisId, start, end);
    }

    /**
     * Returns the list of production environment names for a given analysis.
     */
    protected List<String> getProductionEnvironments(UUID analysisId) {
        return environmentConfigRepository.findByDoraAnalysisIdAndIsProductionTrue(analysisId)
                .stream()
                .map(DoraEnvironmentConfigJpaEntity::getEnvironmentName)
                .toList();
    }

    /**
     * Returns all configured environment names for a given analysis.
     */
    protected List<String> getAllEnvironments(UUID analysisId) {
        return environmentConfigRepository.findByDoraAnalysisIdAndEnabledTrue(analysisId)
                .stream()
                .map(DoraEnvironmentConfigJpaEntity::getEnvironmentName)
                .toList();
    }
}
