package com.bemacro.specification.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for policy configuration (thresholds and grace periods).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyConfigDto {

    /**
     * Grace period for status transitions (in hours).
     * Default: 4
     */
    private Integer gracePeriodHours;

    /**
     * Threshold for detecting zombie items (in days).
     * Default: 14
     */
    private Integer zombieThresholdDays;

    /**
     * Threshold for ping-pong detection (number of regressions).
     * Default: 3
     */
    private Integer pingPongThreshold;

    /**
     * Threshold for stale items (in days).
     * Default: 7
     */
    private Integer staleThresholdDays;

    /**
     * Threshold for long cycle time warning (in hours).
     * Default: 168 (7 days)
     */
    private Integer longCycleTimeHours;
}
