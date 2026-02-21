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
public class RecoveryTimeMetric {
    private double medianMinutes;
    private double meanMinutes;
    private DoraMetricLevel level;
}
