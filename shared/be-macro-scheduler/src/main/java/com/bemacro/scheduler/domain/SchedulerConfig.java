package com.bemacro.scheduler.domain;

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
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfig {

    private Boolean schedulerEnabled;

    /**
     * How often to run sync (fetch new data), in minutes.
     */
    private Integer fetchIntervalMinutes;

    /**
     * How often to run reanalysis (recalculate metrics), in hours.
     */
    private Integer reanalysisIntervalHours;

    private Integer initialSyncDays;

    private java.time.LocalDate analysisStartDate;

    private Integer inactiveThresholdDays;

    private Integer maxRetries;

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

    public java.time.LocalDate getEffectiveStartDate() {
        if (analysisStartDate != null) {
            return analysisStartDate;
        }
        int days = initialSyncDays != null ? initialSyncDays : 3650;
        return java.time.LocalDate.now().minusDays(days);
    }
}
