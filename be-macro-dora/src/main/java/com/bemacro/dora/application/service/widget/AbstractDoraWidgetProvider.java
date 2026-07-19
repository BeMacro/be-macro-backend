package com.bemacro.dora.application.service.widget;

import com.bemacro.dora.application.port.output.DoraEnvironmentConfigRepository;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraAnalysisRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.model.enums.DoraMetricLevel;
import com.bemacro.exception.ResourceNotFoundException;
import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.ComparisonValue;
import org.apache.commons.lang3.StringUtils;
import com.bemacro.widget.application.dto.response.ScorecardWidgetData;
import com.bemacro.widget.application.dto.response.WidgetData;
import com.bemacro.statistics.StatisticsCalculator;
import com.bemacro.widget.application.service.BaseWidgetProvider;
import lombok.extern.slf4j.Slf4j;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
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
    protected final DoraEnvironmentConfigRepository environmentConfigRepository;

    protected AbstractDoraWidgetProvider(
            DoraAnalysisRepository doraAnalysisRepository,
            DeploymentRepository deploymentRepository,
            DoraMetricSnapshotRepository snapshotRepository,
            DoraEnvironmentConfigRepository environmentConfigRepository,
            StatisticsCalculator stats) {
        super(stats);
        this.doraAnalysisRepository = doraAnalysisRepository;
        this.deploymentRepository = deploymentRepository;
        this.snapshotRepository = snapshotRepository;
        this.environmentConfigRepository = environmentConfigRepository;
    }

    @Override
    public Class<DoraWidgetRequest> getRequestClass() {
        return DoraWidgetRequest.class;
    }

    // ==================== DORA Helper Methods ====================

    /**
     * Fetches the DoraAnalysis entity by analysisId from the request.
     */
    protected DoraAnalysis getAnalysis(UUID analysisId) {
        return doraAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("DoraAnalysis", analysisId));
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
        if (StringUtils.isNotBlank(request.getEnvironment())) {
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
                .map(DoraEnvironmentConfig::getEnvironmentName)
                .toList();
    }

    /**
     * Returns all configured environment names for a given analysis.
     */
    protected List<String> getAllEnvironments(UUID analysisId) {
        return environmentConfigRepository.findByDoraAnalysisIdAndEnabledTrue(analysisId)
                .stream()
                .map(DoraEnvironmentConfig::getEnvironmentName)
                .toList();
    }

    // ==================== Scorecard Helper ====================

    /**
     * Builds a metric scorecard from the latest snapshot.
     * Shared by all 4 DORA scorecard widgets (DF, LT, CFR, FDRT).
     */
    protected ScorecardWidgetData buildMetricScorecard(
            UUID analysisId,
            java.util.function.Function<DoraMetricSnapshot, Double> valueExtractor,
            java.util.function.Function<DoraMetricSnapshot, DoraMetricLevel> levelExtractor,
            String suffix) {
        DoraMetricSnapshot snapshot = getLatestSnapshot(analysisId)
                .orElseGet(() -> {
                    log.info("No metric snapshot found for analysis {}", analysisId);
                    return null;
                });

        if (snapshot == null) {
            return buildEmptyScorecard(suffix);
        }
        double currentValue = Objects.nonNull(valueExtractor.apply(snapshot))
                ? valueExtractor.apply(snapshot) : 0.0;
        String levelDescription = Objects.nonNull(levelExtractor.apply(snapshot))
                ? levelExtractor.apply(snapshot).getDisplayName() : "N/A";

        ComparisonValue comparison = ComparisonValue.builder()
                .current(Math.round(currentValue * 100.0) / 100.0)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(suffix)
                .description(levelDescription)
                .build();
    }

    private ScorecardWidgetData buildEmptyScorecard(String suffix) {
        ComparisonValue comparison = ComparisonValue.builder()
                .current(0.0)
                .previous(null)
                .changePercentage(null)
                .direction(TrendDirection.STABLE)
                .build();

        return ScorecardWidgetData.builder()
                .value(comparison)
                .suffix(suffix)
                .description("No data available")
                .build();
    }
}
