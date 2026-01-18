package com.bemacro.specification.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

/**
 * Embeddable for policy configuration (thresholds and grace periods).
 */
@Embeddable
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyConfig {

    @Column(name = "grace_period_hours")
    private Integer gracePeriodHours;

    @Column(name = "zombie_threshold_days")
    private Integer zombieThresholdDays;

    @Column(name = "ping_pong_threshold")
    private Integer pingPongThreshold;
}
