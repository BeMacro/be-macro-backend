package com.bemacro.specification.infrastructure.adapter.persistence.entity.embeddable;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchedulerConfigJpaEmbeddable {

    @Column(name = "scheduler_enabled")
    @Builder.Default
    private Boolean enabled = true;

    @Column(name = "sync_interval_minutes")
    @Builder.Default
    private Integer syncIntervalMinutes = 30;

    @Column(name = "initial_sync_days")
    @Builder.Default
    private Integer initialSyncDays = 365;

    @Column(name = "reanalysis_interval_hours")
    @Builder.Default
    private Integer reanalysisIntervalHours = 24;
}
