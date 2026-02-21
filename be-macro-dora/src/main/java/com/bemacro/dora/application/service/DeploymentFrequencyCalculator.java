package com.bemacro.dora.application.service;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.valueobject.DeploymentFrequencyMetric;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Calculates Deployment Frequency metric.
 * DF = number of production deployments / period days
 */
@Component
@RequiredArgsConstructor
public class DeploymentFrequencyCalculator {

    private final DoraMetricLevelClassifier classifier;

    public DeploymentFrequencyMetric calculate(List<Deployment> productionDeployments, Instant periodStart, Instant periodEnd) {
        int count = productionDeployments.size();
        long periodDays = Duration.between(periodStart, periodEnd).toDays();
        if (periodDays <= 0) periodDays = 1;

        double frequencyPerDay = (double) count / periodDays;

        return DeploymentFrequencyMetric.builder()
                .deploymentCount(count)
                .frequencyPerDay(frequencyPerDay)
                .level(classifier.classifyDeploymentFrequency(frequencyPerDay))
                .build();
    }
}
