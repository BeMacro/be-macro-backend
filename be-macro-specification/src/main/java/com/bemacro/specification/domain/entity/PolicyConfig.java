package com.bemacro.specification.domain.entity;

import lombok.*;

/**
 * Embeddable for policy configuration (thresholds and grace periods).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyConfig {

    /**
     * Grace period for status transitions (in hours).
     * Brief transitions within this period may be ignored.
     * Default: 4 hours
     */
    @Builder.Default
    private Integer gracePeriodHours = 4;

    /**
     * Threshold for detecting zombie items (in days).
     * Items stuck in any phase longer than this are flagged.
     * Default: 14 days
     */
    @Builder.Default
    private Integer zombieThresholdDays = 14;

    /**
     * Threshold for ping-pong detection (number of regressions).
     * Items with more regressions than this are flagged.
     * Default: 3
     */
    @Builder.Default
    private Integer pingPongThreshold = 3;

    /**
     * Threshold for stale items (in days).
     * Items with no activity longer than this are flagged.
     * Default: 7 days
     */
    @Builder.Default
    private Integer staleThresholdDays = 7;

    /**
     * Threshold for long cycle time warning (in hours).
     * Items with cycle time longer than this are flagged.
     * Default: 168 hours (7 days)
     */
    @Builder.Default
    private Integer longCycleTimeHours = 168;
}
