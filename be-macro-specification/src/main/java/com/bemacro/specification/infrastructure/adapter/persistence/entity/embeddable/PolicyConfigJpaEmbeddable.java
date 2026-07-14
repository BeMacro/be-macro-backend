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
public class PolicyConfigJpaEmbeddable {

    @Column(name = "grace_period_hours")
    @Builder.Default
    private Integer gracePeriodHours = 4;

    @Column(name = "zombie_threshold_days")
    @Builder.Default
    private Integer zombieThresholdDays = 14;

    @Column(name = "ping_pong_threshold")
    @Builder.Default
    private Integer pingPongThreshold = 3;

    @Column(name = "stale_threshold_days")
    @Builder.Default
    private Integer staleThresholdDays = 7;

    @Column(name = "long_cycle_time_hours")
    @Builder.Default
    private Integer longCycleTimeHours = 168;
}
