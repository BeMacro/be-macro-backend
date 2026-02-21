package com.bemacro.dora.domain.valueobject;

import com.bemacro.dora.model.enums.DoraMetricLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DoraMetrics {
    private DeploymentFrequencyMetric deploymentFrequency;
    private LeadTimeMetric leadTime;
    private ChangeFailureRateMetric changeFailureRate;
    private RecoveryTimeMetric recoveryTime;
    private DoraMetricLevel overallLevel;
}
