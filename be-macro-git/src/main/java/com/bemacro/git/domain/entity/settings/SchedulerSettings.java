package com.bemacro.git.domain.entity.settings;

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
public class SchedulerSettings {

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

    /**
     * How often the runner wakes up (minutes). Single value for sync and reanalysis checks.
     * Source for {@link com.bemacro.scheduler.application.port.input.SchedulerRunIntervalProvider#getRunIntervalMinutes()}.
     */
    @Column(name = "run_interval_minutes")
    private Integer runIntervalMinutes;

    /** @deprecated Prefer {@link #runIntervalMinutes}. Kept for backward compatibility. */
    @Deprecated
    @Column(name = "scheduler_check_interval_minutes")
    private Integer schedulerCheckIntervalMinutes;

    /** @deprecated Replaced by single {@link #runIntervalMinutes}. */
    @Deprecated
    @Column(name = "reanalysis_check_interval_minutes")
    private Integer reanalysisCheckIntervalMinutes;
}
