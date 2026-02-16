package com.bemacro.bottleneck.application.dto.widget;

import com.bemacro.bottleneck.domain.valueobject.BottleneckTrendDirection;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of comparing bottleneck metrics between two periods.
 * Used for showing improvement/degradation in widgets.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeriodComparisonResult {

    // Absolute changes (current - previous)
    private int criticalChange;
    private int warningChange;
    private int infoChange;

    // Percentage changes
    private double criticalPercentageChange;
    private double warningPercentageChange;
    private double infoPercentageChange;

    // Trend directions (IMPROVED, DEGRADED, STABLE)
    private BottleneckTrendDirection criticalTrend;
    private BottleneckTrendDirection warningTrend;
    private BottleneckTrendDirection infoTrend;

    // Health score comparison
    private double healthScoreDelta;
    private BottleneckTrendDirection healthTrend;

    /**
     * Create a comparison result indicating no change.
     */
    public static PeriodComparisonResult noChange() {
        return PeriodComparisonResult.builder()
            .criticalChange(0)
            .warningChange(0)
            .infoChange(0)
            .criticalPercentageChange(0.0)
            .warningPercentageChange(0.0)
            .infoPercentageChange(0.0)
            .criticalTrend(BottleneckTrendDirection.STABLE)
            .warningTrend(BottleneckTrendDirection.STABLE)
            .infoTrend(BottleneckTrendDirection.STABLE)
            .healthScoreDelta(0.0)
            .healthTrend(BottleneckTrendDirection.STABLE)
            .build();
    }
}
