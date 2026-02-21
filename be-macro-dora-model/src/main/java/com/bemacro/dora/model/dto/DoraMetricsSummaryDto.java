package com.bemacro.dora.model.dto;

import com.bemacro.dora.model.enums.DoraMetricLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Summary DTO for all 4 DORA metrics.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraMetricsSummaryDto {

    // Deployment Frequency
    private Double deploymentFrequencyPerDay;
    private DoraMetricLevel dfLevel;

    // Lead Time for Changes (minutes)
    private Double leadTimeMedianMinutes;
    private DoraMetricLevel ltLevel;

    // Change Failure Rate
    private Double changeFailureRatePercent;
    private DoraMetricLevel cfrLevel;

    // Failed Deployment Recovery Time (minutes)
    private Double recoveryTimeMedianMinutes;
    private DoraMetricLevel fdrtLevel;

    // Overall
    private DoraMetricLevel overallLevel;
}
