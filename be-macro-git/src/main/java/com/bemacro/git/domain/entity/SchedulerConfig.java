package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.LocalDate;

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

    // ============ SCHEDULER TIMING ============

    /**
     * Whether scheduler is enabled for this analysis.
     * Default: true (from global settings)
     */
    @Column(name = "scheduler_enabled")
    private Boolean schedulerEnabled;

    /**
     * Fetch interval in minutes.
     * How often to check for new commits/PRs.
     * Default: 15 minutes (from global settings)
     */
    @Column(name = "fetch_interval_minutes")
    private Integer fetchIntervalMinutes;

    /**
     * Reanalysis interval in hours.
     * How often to recalculate metrics.
     * Default: 24 hours (from global settings)
     */
    @Column(name = "reanalysis_interval_hours")
    private Integer reanalysisIntervalHours;

    // ============ ANALYSIS TIMEFRAME ============

    /**
     * Initial sync days.
     * How far back to fetch on first sync.
     * Default: 730 days / 2 years (from global settings)
     */
    @Column(name = "initial_sync_days")
    private Integer initialSyncDays;

    /**
     * Custom analysis start date.
     * If set, overrides initialSyncDays.
     * Use this for precise date control.
     */
    @Column(name = "analysis_start_date")
    private LocalDate analysisStartDate;

    // ============ ACTIVITY & HEALTH ============

    /**
     * Inactive threshold in days.
     * Repository is marked inactive if no commits within this period.
     * Default: 30 days (from global settings)
     */
    @Column(name = "inactive_threshold_days")
    private Integer inactiveThresholdDays;

    // ============ RETRY SETTINGS ============

    /**
     * Maximum retries on failure.
     * Default: 3 (from global settings)
     */
    @Column(name = "max_retries")
    private Integer maxRetries;

    /**
     * Retry delay in milliseconds.
     * Default: 60000 / 1 minute (from global settings)
     */
    @Column(name = "retry_delay_ms")
    private Long retryDelayMs;

    // ============ UTILITY METHODS ============

    /**
     * Checks if any setting is overridden (non-null).
     */
    public boolean hasOverrides() {
        return schedulerEnabled != null
                || fetchIntervalMinutes != null
                || reanalysisIntervalHours != null
                || initialSyncDays != null
                || analysisStartDate != null
                || inactiveThresholdDays != null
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

    /**
     * Creates default config with standard values.
     */
    public static SchedulerConfig defaults() {
        return SchedulerConfig.builder()
                .schedulerEnabled(true)
                .fetchIntervalMinutes(15)
                .reanalysisIntervalHours(24)
                .initialSyncDays(3650) // 10 years
                .inactiveThresholdDays(30)
                .maxRetries(3)
                .retryDelayMs(60000L)
                .build();
    }

    /**
     * Gets effective start date based on settings.
     * If analysisStartDate is set, returns that.
     * Otherwise calculates from initialSyncDays.
     */
    public LocalDate getEffectiveStartDate() {
        if (analysisStartDate != null) {
            return analysisStartDate;
        }
        int days = initialSyncDays != null ? initialSyncDays : 3650;
        return LocalDate.now().minusDays(days);
    }
}
