package com.bemacro.specification.domain.entity;

import lombok.*;
import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSpecificationSchedulerSettings {

    private UUID id;

    @Builder.Default
    private Boolean schedulerEnabled = true;

    @Builder.Default
    private Integer syncIntervalMinutes = 30;

    @Builder.Default
    private Integer reanalysisIntervalHours = 24;

    @Builder.Default
    private Integer initialSyncDays = 365;

    private Integer inactiveThresholdDays;

    private Integer maxRetries;

    private Long retryDelayMs;

    private Integer runIntervalMinutes;

    private Instant createdAt;

    private Instant updatedAt;

    private String updatedBy;

    public static GlobalSpecificationSchedulerSettings createDefault() {
        return GlobalSpecificationSchedulerSettings.builder()
                .schedulerEnabled(true)
                .syncIntervalMinutes(30)
                .reanalysisIntervalHours(24)
                .initialSyncDays(365)
                .inactiveThresholdDays(30)
                .maxRetries(3)
                .retryDelayMs(60000L)
                .runIntervalMinutes(5)
                .build();
    }
}
