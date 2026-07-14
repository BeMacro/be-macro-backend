package com.bemacro.specification.infrastructure.adapter.persistence.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "global_specification_scheduler_settings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GlobalSpecificationSchedulerSettingsJpaEntity {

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
}
