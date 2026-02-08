package com.bemacro.scheduler.presentation.dto;

import lombok.Builder;

import java.util.UUID;

/**
 * Response DTO for scheduler settings (global or scope-specific).
 * Same structure for Development, Specification, DORA, etc.; only the API path changes
 * (e.g. /settings/development/scheduler vs /settings/specification/scheduler).
 *
 * @author Omer Karabas
 */
@Builder
public record SchedulerSettingsDto(
        UUID id,

        Boolean schedulerEnabled,

        /** How often each analysis runs sync (minutes). E.g. 15, 20. */
        Integer fetchIntervalMinutes,

        /** How often reanalysis runs (hours). E.g. 24. */
        Integer reanalysisIntervalHours,

        Integer initialSyncDays,
        Integer inactiveThresholdDays,
        Integer maxRetries,
        Long retryDelayMs,

        /** How often the runner wakes up (minutes). Single value for all checks. E.g. 60. */
        Integer runIntervalMinutes
) {}
