package com.bemacro.dora.application.service;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.port.output.DeploymentRepository;
import com.bemacro.dora.domain.valueobject.RecoveryTimeMetric;
import com.bemacro.dora.model.enums.DoraMetricLevel;
import com.bemacro.statistics.StatisticsCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Calculates Failed Deployment Recovery Time (FDRT/MTTR) metric.
 * Recovery Time = next successful deployment completedAt - failed deployment completedAt
 * (same environment)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RecoveryTimeCalculator {

    private final DeploymentRepository deploymentRepository;
    private final DoraMetricLevelClassifier classifier;
    private final StatisticsCalculator stats;

    public RecoveryTimeMetric calculate(List<Deployment> productionDeployments, UUID analysisId) {
        List<Deployment> failedDeployments = productionDeployments.stream()
                .filter(d -> Objects.nonNull(d.getStatus()) && d.getStatus().isFailed())
                .filter(d -> Objects.nonNull(d.getCompletedAt()))
                .toList();

        if (failedDeployments.isEmpty()) {
            return RecoveryTimeMetric.builder()
                    .medianMinutes(0)
                    .meanMinutes(0)
                    .level(DoraMetricLevel.ELITE)
                    .build();
        }

        List<Double> recoveryTimes = new ArrayList<>();
        for (Deployment failed : failedDeployments) {
            var nextSuccess = deploymentRepository.findNextSuccessfulDeployment(
                    analysisId, failed.getEnvironment(), failed.getCompletedAt());

            nextSuccess.filter(next -> Objects.nonNull(next.getCompletedAt()))
                .map(next -> (double) Duration.between(failed.getCompletedAt(), next.getCompletedAt()).toMinutes())
                .filter(minutes -> minutes >= 0)
                .ifPresent(recoveryTimes::add);
        }

        if (recoveryTimes.isEmpty()) {
            log.warn("No recovery times could be calculated for analysis {}", analysisId);
            return RecoveryTimeMetric.builder()
                    .medianMinutes(0)
                    .meanMinutes(0)
                    .level(DoraMetricLevel.LOW)
                    .build();
        }

        double median = stats.calculateMedian(recoveryTimes);
        double mean = stats.calculateMean(recoveryTimes);

        return RecoveryTimeMetric.builder()
                .medianMinutes(median)
                .meanMinutes(mean)
                .level(classifier.classifyRecoveryTime(median))
                .build();
    }
}
