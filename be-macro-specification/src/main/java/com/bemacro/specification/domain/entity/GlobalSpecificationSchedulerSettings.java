package com.bemacro.specification.domain.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
import java.util.UUID;

/**
 * Global scheduler settings for Specification Analysis.
 * Stored in global_specification_scheduler_settings table.
 * Used by be-macro-scheduler module via SchedulerSettingsRepository.
 *
 * @author Omer Karabas
 */
@Entity
@Table(name = "global_specification_scheduler_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSpecificationSchedulerSettings {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "scheduler_enabled", nullable = false)
    @Builder.Default
    private Boolean schedulerEnabled = true;

    @Column(name = "sync_interval_minutes", nullable = false)
    @Builder.Default
    private Integer syncIntervalMinutes = 30;

    @Column(name = "reanalysis_interval_hours", nullable = false)
    @Builder.Default
    private Integer reanalysisIntervalHours = 24;

    @Column(name = "initial_sync_days", nullable = false)
    @Builder.Default
    private Integer initialSyncDays = 365;

    @Column(name = "inactive_threshold_days")
    private Integer inactiveThresholdDays;

    @Column(name = "max_retries")
    private Integer maxRetries;

    @Column(name = "retry_delay_ms")
    private Long retryDelayMs;

    @Column(name = "run_interval_minutes")
    private Integer runIntervalMinutes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    @Column(name = "updated_by")
    private String updatedBy;

    @PrePersist
    protected void onCreate() {
        createdAt = Instant.now();
        updatedAt = Instant.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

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
