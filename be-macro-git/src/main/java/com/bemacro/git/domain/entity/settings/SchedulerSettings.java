package com.bemacro.git.domain.entity.settings;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerSettings {

    private UUID id;

    private Boolean schedulerEnabled;

    private Integer fetchIntervalMinutes;

    private Integer reanalysisIntervalHours;

    private Integer initialSyncDays;

    private Integer inactiveThresholdDays;

    private Integer maxRetries;

    private Long retryDelayMs;

    private Integer runIntervalMinutes;
}
