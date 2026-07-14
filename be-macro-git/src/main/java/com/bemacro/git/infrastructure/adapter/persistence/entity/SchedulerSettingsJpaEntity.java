package com.bemacro.git.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

@Entity
@Table(name = "scheduler_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerSettingsJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scheduler_enabled")
    private Boolean schedulerEnabled;

    @Column(name = "fetch_interval_minutes")
    private Integer fetchIntervalMinutes;

    @Column(name = "reanalysis_interval_hours")
    private Integer reanalysisIntervalHours;

    @Column(name = "initial_sync_days")
    private Integer initialSyncDays;

    @Column(name = "inactive_threshold_days")
    private Integer inactiveThresholdDays;

    @Column(name = "max_retries")
    private Integer maxRetries;

    @Column(name = "retry_delay_ms")
    private Long retryDelayMs;

    @Column(name = "run_interval_minutes")
    private Integer runIntervalMinutes;
}
