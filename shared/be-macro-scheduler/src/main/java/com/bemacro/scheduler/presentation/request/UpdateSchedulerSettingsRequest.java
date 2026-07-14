package com.bemacro.scheduler.presentation.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for updating scheduler settings (PATCH-style: only provided fields are updated).
 * Used for GET/PUT /settings/{scope}/scheduler (e.g. development, specification).
 *
 * @author Omer Karabas
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSchedulerSettingsRequest {

    private Boolean schedulerEnabled;

    @Positive @Max(1440)
    private Integer fetchIntervalMinutes;

    @Positive @Max(168)
    private Integer reanalysisIntervalHours;

    @Positive @Max(3650)
    private Integer initialSyncDays;

    @Positive @Max(365)
    private Integer inactiveThresholdDays;

    @Positive @Max(10)
    private Integer maxRetries;

    @Positive
    private Long retryDelayMs;

    /** Runner: how often to wake up (minutes). E.g. 60. */
    @Positive @Max(1440)
    private Integer runIntervalMinutes;
}
