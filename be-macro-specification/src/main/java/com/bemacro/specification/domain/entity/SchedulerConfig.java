package com.bemacro.specification.domain.entity;

import lombok.*;

/**
 * Embeddable for scheduler configuration.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfig {

    /**
     * Whether the scheduler is enabled for this analysis.
     */
    @Builder.Default
    private Boolean enabled = true;

    /**
     * How often to sync new data from the source (in minutes).
     * Default: 30 minutes
     */
    @Builder.Default
    private Integer syncIntervalMinutes = 30;

    /**
     * How far back to look when doing initial sync (in days).
     * Default: 365 days (1 year)
     */
    @Builder.Default
    private Integer initialSyncDays = 365;

    /**
     * How often to recalculate metrics from raw data (in hours).
     * Default: 24 hours
     */
    @Builder.Default
    private Integer reanalysisIntervalHours = 24;
}
