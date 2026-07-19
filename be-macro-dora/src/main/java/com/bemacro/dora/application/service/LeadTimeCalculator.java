package com.bemacro.dora.application.service;

import com.bemacro.dora.application.port.output.DevelopmentAnalysisQueryPort;
import com.bemacro.dora.domain.entity.Deployment;
import com.bemacro.dora.domain.valueobject.LeadTimeMetric;
import com.bemacro.dora.model.enums.DoraMetricLevel;
import com.bemacro.statistics.StatisticsCalculator;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Calculates Lead Time for Changes metric.
 * Lead Time = deployment.completedAt - commit.authorDate
 * Uses linked DevelopmentAnalysis data to find commit timestamps.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LeadTimeCalculator {

    private final DevelopmentAnalysisQueryPort developmentAnalysisQueryPort;
    private final DoraMetricLevelClassifier classifier;
    private final StatisticsCalculator stats;

    public LeadTimeMetric calculate(List<Deployment> productionDeployments, List<UUID> developmentAnalysisIds) {
        if (productionDeployments.isEmpty() || developmentAnalysisIds.isEmpty()) {
            return LeadTimeMetric.builder()
                    .medianMinutes(0)
                    .meanMinutes(0)
                    .p90Minutes(0)
                    .level(DoraMetricLevel.LOW)
                    .build();
        }

        // Collect commit SHAs from deployments
        Set<String> commitShas = productionDeployments.stream()
                .map(Deployment::getCommitSha)
                .filter(Objects::nonNull)
                .filter(sha -> StringUtils.isNotBlank(sha))
                .collect(Collectors.toSet());

        if (commitShas.isEmpty()) {
            log.warn("No commit SHAs found in production deployments, cannot calculate lead time");
            return LeadTimeMetric.builder()
                    .medianMinutes(0)
                    .meanMinutes(0)
                    .p90Minutes(0)
                    .level(DoraMetricLevel.LOW)
                    .build();
        }

        // Batch fetch commits
        var commits = developmentAnalysisQueryPort.findCommitsByShas(developmentAnalysisIds, commitShas);
        Map<String, DevelopmentAnalysisQueryPort.CommitBasicInfo> commitMap = commits.stream()
                .collect(Collectors.toMap(DevelopmentAnalysisQueryPort.CommitBasicInfo::sha, c -> c, (a, b) -> a));

        // Calculate lead times
        List<Double> leadTimes = new ArrayList<>();
        for (Deployment deployment : productionDeployments) {
            if (Objects.isNull(deployment.getCommitSha()) || Objects.isNull(deployment.getCompletedAt())) continue;

            var commit = commitMap.get(deployment.getCommitSha());
            if (Objects.isNull(commit) || Objects.isNull(commit.authorDate())) continue;

            double minutes = Duration.between(commit.authorDate(), deployment.getCompletedAt()).toMinutes();
            if (minutes >= 0) {
                leadTimes.add(minutes);
            }
        }

        if (leadTimes.isEmpty()) {
            return LeadTimeMetric.builder()
                    .medianMinutes(0)
                    .meanMinutes(0)
                    .p90Minutes(0)
                    .level(DoraMetricLevel.LOW)
                    .build();
        }

        double median = stats.calculateMedian(leadTimes);
        double mean = stats.calculateMean(leadTimes);
        double p90 = calculateP90(leadTimes);

        return LeadTimeMetric.builder()
                .medianMinutes(median)
                .meanMinutes(mean)
                .p90Minutes(p90)
                .level(classifier.classifyLeadTime(median))
                .build();
    }

    private double calculateP90(List<Double> values) {
        if (values.isEmpty()) return 0;
        List<Double> sorted = values.stream().sorted().toList();
        int index = (int) Math.ceil(sorted.size() * 0.9) - 1;
        return sorted.get(Math.max(0, index));
    }
}
