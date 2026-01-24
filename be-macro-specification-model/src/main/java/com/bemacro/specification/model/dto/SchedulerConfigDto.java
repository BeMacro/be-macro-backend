package com.bemacro.specification.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for scheduler configuration.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfigDto {

    /**
     * Whether the scheduler is enabled.
     * Default: true
     */
    private Boolean enabled;

    /**
     * Sync interval in minutes.
     * Default: 30
     */
    private Integer syncIntervalMinutes;

    /**
     * Initial sync lookback in days.
     * Default: 365
     */
    private Integer initialSyncDays;

    /**
     * Reanalysis interval in hours.
     * Default: 24
     */
    private Integer reanalysisIntervalHours;
}
