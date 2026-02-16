package com.bemacro.bottleneck.application.service.widget.util;

import com.bemacro.bottleneck.application.dto.widget.HealthScoreResult;
import com.bemacro.bottleneck.application.dto.widget.PeriodComparisonResult;
import com.bemacro.bottleneck.application.dto.widget.SeverityCountsDto;
import com.bemacro.bottleneck.domain.valueobject.BottleneckTrendDirection;
import com.bemacro.widget.math.StatisticsCalculator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Calculator service for bottleneck metrics.
 * Provides centralized calculations for health score, severity aggregation,
 * and period comparison that work across all modules.
 */
@Component
@RequiredArgsConstructor
public class BottleneckMathCalculator {

    private final StatisticsCalculator statisticsCalculator;

    /**
     * Calculate health score as percentage of OK bottleneck types.
     * Health Score = (OK types / Total types) * 100
     *
     * @param triggeredTypeCodes Set of bottleneck type codes that are triggered
     * @param totalTypes Total number of possible bottleneck types
     * @return Health score result with percentage and counts
     */
    public HealthScoreResult calculateHealthScore(
            Set<String> triggeredTypeCodes,
            int totalTypes) {

        int triggeredCount = triggeredTypeCodes.size();
        int okCount = totalTypes - triggeredCount;
        double healthScore = totalTypes == 0 ? 100.0 : ((double) okCount / totalTypes) * 100.0;

        return HealthScoreResult.builder()
            .healthScore(healthScore)
            .okTypesCount(okCount)
            .totalTypesCount(totalTypes)
            .build();
    }

    /**
     * Calculate health score from severity counts.
     *
     * @param severityCounts Aggregated severity counts
     * @param totalTypes Total number of possible bottleneck types
     * @param uniqueTriggeredTypes Number of unique triggered type codes
     * @return Health score result
     */
    public HealthScoreResult calculateHealthScore(
            SeverityCountsDto severityCounts,
            int totalTypes,
            int uniqueTriggeredTypes) {

        int okCount = totalTypes - uniqueTriggeredTypes;
        double healthScore = totalTypes == 0 ? 100.0 : ((double) okCount / totalTypes) * 100.0;

        return HealthScoreResult.builder()
            .healthScore(healthScore)
            .okTypesCount(okCount)
            .totalTypesCount(totalTypes)
            .severityCounts(severityCounts)
            .build();
    }

    /**
     * Aggregate severity counts from a list of bottleneck result entries.
     * Each entry should have a "severity" key with value CRITICAL, WARNING, or INFO.
     *
     * @param results List of bottleneck results as maps
     * @return Aggregated severity counts
     */
    public SeverityCountsDto aggregateSeverityCounts(List<Map<String, Object>> results) {
        if (results == null || results.isEmpty()) {
            return SeverityCountsDto.empty();
        }

        int critical = 0;
        int warning = 0;
        int info = 0;

        for (Map<String, Object> result : results) {
            Object severity = result.get("severity");
            if (severity == null) continue;

            String severityStr = severity.toString();
            switch (severityStr) {
                case "CRITICAL" -> critical++;
                case "WARNING" -> warning++;
                case "INFO" -> info++;
            }
        }

        return SeverityCountsDto.builder()
            .criticalCount(critical)
            .warningCount(warning)
            .infoCount(info)
            .totalCount(critical + warning + info)
            .build();
    }

    /**
     * Aggregate severity counts by severity string values.
     *
     * @param severityValues List of severity string values
     * @return Aggregated severity counts
     */
    public SeverityCountsDto aggregateBySeverityValues(List<String> severityValues) {
        if (severityValues == null || severityValues.isEmpty()) {
            return SeverityCountsDto.empty();
        }

        Map<String, Long> counts = severityValues.stream()
            .collect(Collectors.groupingBy(s -> s, Collectors.counting()));

        return SeverityCountsDto.builder()
            .criticalCount(counts.getOrDefault("CRITICAL", 0L).intValue())
            .warningCount(counts.getOrDefault("WARNING", 0L).intValue())
            .infoCount(counts.getOrDefault("INFO", 0L).intValue())
            .totalCount(severityValues.size())
            .build();
    }

    /**
     * Calculate period comparison between current and previous severity counts.
     *
     * @param current Current period severity counts
     * @param previous Previous period severity counts
     * @return Period comparison result with changes and trends
     */
    public PeriodComparisonResult calculateComparison(
            SeverityCountsDto current,
            SeverityCountsDto previous) {

        if (current == null) current = SeverityCountsDto.empty();
        if (previous == null) previous = SeverityCountsDto.empty();

        int criticalChange = current.getCriticalCount() - previous.getCriticalCount();
        int warningChange = current.getWarningCount() - previous.getWarningCount();
        int infoChange = current.getInfoCount() - previous.getInfoCount();

        return PeriodComparisonResult.builder()
            .criticalChange(criticalChange)
            .warningChange(warningChange)
            .infoChange(infoChange)
            .criticalPercentageChange(
                statisticsCalculator.calculateTrend(current.getCriticalCount(), previous.getCriticalCount()))
            .warningPercentageChange(
                statisticsCalculator.calculateTrend(current.getWarningCount(), previous.getWarningCount()))
            .infoPercentageChange(
                statisticsCalculator.calculateTrend(current.getInfoCount(), previous.getInfoCount()))
            .criticalTrend(BottleneckTrendDirection.determine(
                current.getCriticalCount(), previous.getCriticalCount()))
            .warningTrend(BottleneckTrendDirection.determine(
                current.getWarningCount(), previous.getWarningCount()))
            .infoTrend(BottleneckTrendDirection.determine(
                current.getInfoCount(), previous.getInfoCount()))
            .build();
    }

    /**
     * Calculate period comparison including health score delta.
     *
     * @param currentHealth Current period health score result
     * @param previousHealth Previous period health score result
     * @return Period comparison result with health score delta
     */
    public PeriodComparisonResult calculateFullComparison(
            HealthScoreResult currentHealth,
            HealthScoreResult previousHealth) {

        SeverityCountsDto current = currentHealth != null ? currentHealth.getSeverityCounts() : SeverityCountsDto.empty();
        SeverityCountsDto previous = previousHealth != null ? previousHealth.getSeverityCounts() : SeverityCountsDto.empty();

        PeriodComparisonResult comparison = calculateComparison(current, previous);

        double currentScore = currentHealth != null ? currentHealth.getHealthScore() : 100.0;
        double previousScore = previousHealth != null ? previousHealth.getHealthScore() : 100.0;
        double healthScoreDelta = currentScore - previousScore;

        // For health score, positive delta = IMPROVED (opposite of bottleneck counts)
        BottleneckTrendDirection healthTrend;
        if (Math.abs(healthScoreDelta) < 2.0) {
            healthTrend = BottleneckTrendDirection.STABLE;
        } else {
            healthTrend = healthScoreDelta > 0 ? BottleneckTrendDirection.IMPROVED : BottleneckTrendDirection.DEGRADED;
        }

        return PeriodComparisonResult.builder()
            .criticalChange(comparison.getCriticalChange())
            .warningChange(comparison.getWarningChange())
            .infoChange(comparison.getInfoChange())
            .criticalPercentageChange(comparison.getCriticalPercentageChange())
            .warningPercentageChange(comparison.getWarningPercentageChange())
            .infoPercentageChange(comparison.getInfoPercentageChange())
            .criticalTrend(comparison.getCriticalTrend())
            .warningTrend(comparison.getWarningTrend())
            .infoTrend(comparison.getInfoTrend())
            .healthScoreDelta(healthScoreDelta)
            .healthTrend(healthTrend)
            .build();
    }
}
