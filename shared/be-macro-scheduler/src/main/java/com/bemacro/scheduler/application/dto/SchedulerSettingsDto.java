package com.bemacro.scheduler.application.dto;

import lombok.Builder;

import java.util.UUID;

@Builder
public record SchedulerSettingsDto(
        UUID id,

        Boolean schedulerEnabled,

        Integer fetchIntervalMinutes,

        Integer reanalysisIntervalHours,

        Integer initialSyncDays,
        Integer inactiveThresholdDays,
        Integer maxRetries,
        Long retryDelayMs,

        Integer runIntervalMinutes
) {}
