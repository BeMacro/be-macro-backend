package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Embeddable;

/**
 * Embeddable scheduler configuration for DevelopmentAnalysis.
 * All fields are nullable - null values inherit from GlobalAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfig {

    /**
     * Fetch interval in minutes.
     * How often to check for new commits/PRs.
     * Default: 15 minutes (from global settings)
     */
    private Integer fetchIntervalMinutes;

    /**
     * Reanalysis interval in hours.
     * How often to recalculate metrics.
     * Default: 24 hours (from global settings)
     */
    private Integer reanalysisIntervalHours;

    /**
     * Initial sync days.
     * How far back to fetch on first sync.
     * Default: 730 days / 2 years (from global settings)
     */
    private Integer initialSyncDays;

    /**
     * Whether scheduler is enabled for this analysis.
     * Default: true (from global settings)
     */
    private Boolean schedulerEnabled;

    /**
     * Maximum retries on failure.
     * Default: 3 (from global settings)
     */
    private Integer maxRetries;

    /**
     * Retry delay in milliseconds.
     * Default: 60000 / 1 minute (from global settings)
     */
    private Long retryDelayMs;

    // ============ UTILITY METHODS ============

    /**
     * Checks if any setting is overridden (non-null).
     */
    public boolean hasOverrides() {
        return fetchIntervalMinutes != null
                || reanalysisIntervalHours != null
                || initialSyncDays != null
                || schedulerEnabled != null
                || maxRetries != null
                || retryDelayMs != null;
    }

    /**
     * Creates empty config (all nulls - full inheritance).
     */
    public static SchedulerConfig empty() {
        return new SchedulerConfig();
    }

    /**
     * Creates default enabled config.
     */
    public static SchedulerConfig defaultEnabled() {
        return SchedulerConfig.builder()
                .schedulerEnabled(true)
                .build();
    }
}
