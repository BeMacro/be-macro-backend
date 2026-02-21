package com.bemacro.dora.application.service;

import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.valueobject.ChangeFailureRateMetric;
import com.bemacro.dora.model.enums.DoraMetricLevel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Calculates Change Failure Rate metric.
 * CFR = (failed deployments / total deployments) * 100
 * "Failed" includes FAILURE and ROLLBACK statuses.
 */
@Component
@RequiredArgsConstructor
public class ChangeFailureRateCalculator {

    private final DoraMetricLevelClassifier classifier;

    public ChangeFailureRateMetric calculate(List<Deployment> productionDeployments) {
        int total = productionDeployments.size();
        if (total == 0) {
            return ChangeFailureRateMetric.builder()
                    .totalDeployments(0)
                    .failedDeployments(0)
                    .failureRatePercent(0)
                    .level(DoraMetricLevel.HIGH)
                    .build();
        }

        int failed = (int) productionDeployments.stream()
                .filter(d -> d.getStatus() != null && d.getStatus().isFailed())
                .count();

        double rate = ((double) failed / total) * 100;

        return ChangeFailureRateMetric.builder()
                .totalDeployments(total)
                .failedDeployments(failed)
                .failureRatePercent(rate)
                .level(classifier.classifyChangeFailureRate(rate))
                .build();
    }
}
