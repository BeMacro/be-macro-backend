package com.bemacro.bottleneck.application.dto.widget;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of health score calculation.
 * Health score represents the percentage of bottleneck types that are OK (not triggered).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthScoreResult {

    /**
     * Health score as percentage (0-100).
     * Higher is better - means more bottleneck types are OK.
     */
    private double healthScore;

    /**
     * Number of bottleneck types that are OK (not triggered).
     */
    private int okTypesCount;

    /**
     * Total number of possible bottleneck types.
     */
    private int totalTypesCount;

    /**
     * Severity breakdown for triggered bottlenecks.
     */
    private SeverityCountsDto severityCounts;

    /**
     * Create a perfect health score (all types OK).
     */
    public static HealthScoreResult perfect(int totalTypes) {
        return HealthScoreResult.builder()
            .healthScore(100.0)
            .okTypesCount(totalTypes)
            .totalTypesCount(totalTypes)
            .severityCounts(SeverityCountsDto.empty())
            .build();
    }
}
