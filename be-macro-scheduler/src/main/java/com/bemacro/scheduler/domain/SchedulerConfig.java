package com.bemacro.scheduler.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Shared embeddable scheduler configuration for any analysis entity
 * (Development, Specification, DORA, etc.).
 *
 * Embed in your entity with {@code @Embedded} (optionally {@code @AttributeOverride}
 * if your table uses different column names).
 *
 * @author Omer Karabas
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfig {

    @Column(name = "scheduler_enabled")
    private Boolean schedulerEnabled;

    /**
     * How often to run sync (fetch new data), in minutes.
     */
    @Column(name = "fetch_interval_minutes")
    private Integer fetchIntervalMinutes;

    /**
     * How often to run reanalysis (recalculate metrics), in hours.
     */
    @Column(name = "reanalysis_interval_hours")
    private Integer reanalysisIntervalHours;

    @Column(name = "initial_sync_days")
    private Integer initialSyncDays;

    @Column(name = "analysis_start_date")
    private LocalDate analysisStartDate;

    @Column(name = "inactive_threshold_days")
    private Integer inactiveThresholdDays;

    @Column(name = "max_retries")
    private Integer maxRetries;

    @Column(name = "retry_delay_ms")
    private Long retryDelayMs;

    // ============ Helpers ============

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

    public static SchedulerConfig empty() {
        return new SchedulerConfig();
    }

    public static SchedulerConfig defaultEnabled() {
        return SchedulerConfig.builder()
                .schedulerEnabled(true)
                .build();
    }

    public static SchedulerConfig defaults() {
        return SchedulerConfig.builder()
                .schedulerEnabled(true)
                .fetchIntervalMinutes(15)
                .reanalysisIntervalHours(24)
                .initialSyncDays(3650)
                .inactiveThresholdDays(30)
                .maxRetries(3)
                .retryDelayMs(60000L)
                .build();
    }

    /**
     * Effective interval in minutes for sync (for next-run calculation).
     */
    public int getEffectiveFetchIntervalMinutes() {
        return fetchIntervalMinutes != null ? fetchIntervalMinutes : 15;
    }

    public LocalDate getEffectiveStartDate() {
        if (analysisStartDate != null) {
            return analysisStartDate;
        }
        int days = initialSyncDays != null ? initialSyncDays : 3650;
        return LocalDate.now().minusDays(days);
    }
}
