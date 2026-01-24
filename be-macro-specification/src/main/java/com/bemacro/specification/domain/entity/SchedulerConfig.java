package com.bemacro.specification.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

/**
 * Embeddable for scheduler configuration.
 */
@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfig {

    /**
     * Whether the scheduler is enabled for this analysis.
     */
    @Column(name = "scheduler_enabled")
    @Builder.Default
    private Boolean enabled = true;

    /**
     * How often to sync new data from the source (in minutes).
     * Default: 30 minutes
     */
    @Column(name = "sync_interval_minutes")
    @Builder.Default
    private Integer syncIntervalMinutes = 30;

    /**
     * How far back to look when doing initial sync (in days).
     * Default: 365 days (1 year)
     */
    @Column(name = "initial_sync_days")
    @Builder.Default
    private Integer initialSyncDays = 365;

    /**
     * How often to recalculate metrics from raw data (in hours).
     * Default: 24 hours
     */
    @Column(name = "reanalysis_interval_hours")
    @Builder.Default
    private Integer reanalysisIntervalHours = 24;
}
