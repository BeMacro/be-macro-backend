package com.bemacro.dora.domain.entity;

import com.bemacro.dora.model.enums.DoraMetricLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraMetricSnapshot {
    private UUID id;
    private UUID doraAnalysisId;
    private Instant periodStart;
    private Instant periodEnd;
    // Deployment Frequency
    private Integer deploymentCount;
    private Double deploymentFrequencyPerDay;
    private DoraMetricLevel dfLevel;
    // Lead Time
    private Double leadTimeMedianMinutes;
    private Double leadTimeMeanMinutes;
    private Double leadTimeP90Minutes;
    private DoraMetricLevel ltLevel;
    // Change Failure Rate
    private Integer totalDeploymentsInPeriod;
    private Integer failedDeploymentsInPeriod;
    private Double changeFailureRatePercent;
    private DoraMetricLevel cfrLevel;
    // Recovery Time
    private Double recoveryTimeMedianMinutes;
    private Double recoveryTimeMeanMinutes;
    private DoraMetricLevel fdrtLevel;
    // Overall
    private DoraMetricLevel overallLevel;
    private Instant calculatedAt;
}
