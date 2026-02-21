package com.bemacro.dora.application.service;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.entity.DoraAnalysis;
import com.bemacro.dora.domain.entity.DoraEnvironmentConfig;
import com.bemacro.dora.domain.entity.DoraMetricSnapshot;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.port.output.DoraMetricSnapshotRepository;
import com.bemacro.dora.domain.valueobject.*;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraAnalysisDevelopmentLinkJpaRepository;
import com.bemacro.dora.infrastructure.adapter.persistence.repository.DoraEnvironmentConfigJpaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/**
 * Orchestrates DORA metrics calculation using the four individual calculators.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DoraMetricsCalculationService {

    private final DeploymentRepository deploymentRepository;
    private final DoraMetricSnapshotRepository snapshotRepository;
    private final DoraEnvironmentConfigJpaRepository envConfigRepository;
    private final DoraAnalysisDevelopmentLinkJpaRepository linkRepository;
    private final DeploymentFrequencyCalculator dfCalculator;
    private final LeadTimeCalculator ltCalculator;
    private final ChangeFailureRateCalculator cfrCalculator;
    private final RecoveryTimeCalculator recoveryTimeCalculator;
    private final DoraMetricLevelClassifier levelClassifier;

    private static final int DEFAULT_PERIOD_DAYS = 30;

    @Transactional
    public DoraMetrics calculateMetrics(DoraAnalysis analysis) {
        return calculateMetrics(analysis, DEFAULT_PERIOD_DAYS);
    }

    @Transactional
    public DoraMetrics calculateMetrics(DoraAnalysis analysis, int periodDays) {
        UUID analysisId = analysis.getId();
        Instant periodEnd = Instant.now();
        Instant periodStart = periodEnd.minus(periodDays, ChronoUnit.DAYS);

        log.info("Calculating DORA metrics for analysis {} (period: {} to {})", analysisId, periodStart, periodEnd);

        // Get production environments
        List<String> productionEnvironments = envConfigRepository.findByDoraAnalysisIdAndIsProductionTrue(analysisId)
                .stream()
                .map(config -> config.getEnvironmentName())
                .toList();

        if (productionEnvironments.isEmpty()) {
            log.warn("No production environments configured for analysis {}", analysisId);
        }

        // Get production deployments in period
        List<Deployment> productionDeployments;
        if (productionEnvironments.isEmpty()) {
            productionDeployments = deploymentRepository.findByAnalysisIdAndCompletedAtBetween(analysisId, periodStart, periodEnd);
        } else {
            productionDeployments = deploymentRepository.findByAnalysisIdAndEnvironmentInAndCompletedAtBetween(
                    analysisId, productionEnvironments, periodStart, periodEnd);
        }

        // Get linked development analysis IDs
        List<UUID> devAnalysisIds = linkRepository.findByDoraAnalysisId(analysisId).stream()
                .map(link -> link.getDevelopmentAnalysisId())
                .toList();

        // Calculate each metric
        DeploymentFrequencyMetric df = dfCalculator.calculate(productionDeployments, periodStart, periodEnd);
        LeadTimeMetric lt = ltCalculator.calculate(productionDeployments, devAnalysisIds);
        ChangeFailureRateMetric cfr = cfrCalculator.calculate(productionDeployments);
        RecoveryTimeMetric fdrt = recoveryTimeCalculator.calculate(productionDeployments, analysisId);

        // Overall level
        var overallLevel = levelClassifier.classifyOverall(df.getLevel(), lt.getLevel(), cfr.getLevel(), fdrt.getLevel());

        // Save snapshot
        DoraMetricSnapshot snapshot = DoraMetricSnapshot.builder()
                .doraAnalysisId(analysisId)
                .periodStart(periodStart)
                .periodEnd(periodEnd)
                .deploymentCount(df.getDeploymentCount())
                .deploymentFrequencyPerDay(df.getFrequencyPerDay())
                .dfLevel(df.getLevel())
                .leadTimeMedianMinutes(lt.getMedianMinutes())
                .leadTimeMeanMinutes(lt.getMeanMinutes())
                .leadTimeP90Minutes(lt.getP90Minutes())
                .ltLevel(lt.getLevel())
                .totalDeploymentsInPeriod(cfr.getTotalDeployments())
                .failedDeploymentsInPeriod(cfr.getFailedDeployments())
                .changeFailureRatePercent(cfr.getFailureRatePercent())
                .cfrLevel(cfr.getLevel())
                .recoveryTimeMedianMinutes(fdrt.getMedianMinutes())
                .recoveryTimeMeanMinutes(fdrt.getMeanMinutes())
                .fdrtLevel(fdrt.getLevel())
                .overallLevel(overallLevel)
                .calculatedAt(Instant.now())
                .build();

        snapshotRepository.save(snapshot);
        log.info("DORA metrics calculated for analysis {}: DF={}, LT={}, CFR={}, FDRT={}, Overall={}",
                analysisId, df.getLevel(), lt.getLevel(), cfr.getLevel(), fdrt.getLevel(), overallLevel);

        return DoraMetrics.builder()
                .deploymentFrequency(df)
                .leadTime(lt)
                .changeFailureRate(cfr)
                .recoveryTime(fdrt)
                .overallLevel(overallLevel)
                .build();
    }
}
