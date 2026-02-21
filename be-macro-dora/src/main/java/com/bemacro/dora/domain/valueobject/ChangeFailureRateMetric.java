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
public class ChangeFailureRateMetric {
    private int totalDeployments;
    private int failedDeployments;
    private double failureRatePercent;
    private DoraMetricLevel level;
}
