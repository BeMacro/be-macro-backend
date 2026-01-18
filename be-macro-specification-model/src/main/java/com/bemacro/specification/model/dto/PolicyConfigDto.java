package com.bemacro.specification.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO for policy configuration (thresholds and grace periods).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PolicyConfigDto {

    private Integer gracePeriodHours;

    private Integer zombieThresholdDays;

    private Integer pingPongThreshold;
}
