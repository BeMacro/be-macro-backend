package com.bemacro.bottleneck.application.dto.widget;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Aggregated counts of bottlenecks by severity level.
 * Used for summary widgets and trend calculations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeverityCountsDto {

    private int criticalCount;
    private int warningCount;
    private int infoCount;
    private int totalCount;

    /**
     * Percentage of critical bottlenecks out of total.
     */
    public double getCriticalPercentage() {
        return totalCount == 0 ? 0 : (criticalCount * 100.0) / totalCount;
    }

    /**
     * Percentage of warning bottlenecks out of total.
     */
    public double getWarningPercentage() {
        return totalCount == 0 ? 0 : (warningCount * 100.0) / totalCount;
    }

    /**
     * Percentage of info bottlenecks out of total.
     */
    public double getInfoPercentage() {
        return totalCount == 0 ? 0 : (infoCount * 100.0) / totalCount;
    }

    /**
     * Create an empty counts object (no bottlenecks).
     */
    public static SeverityCountsDto empty() {
        return SeverityCountsDto.builder()
            .criticalCount(0)
            .warningCount(0)
            .infoCount(0)
            .totalCount(0)
            .build();
    }
}
