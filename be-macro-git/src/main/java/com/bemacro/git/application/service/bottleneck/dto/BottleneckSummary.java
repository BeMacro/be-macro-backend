package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Summary counts of bottlenecks by severity.
 */
@Data
@Builder
public class BottleneckSummary {
    private int criticalCount;
    private int warningCount;
    private int infoCount;
    private int okCount;
    
    public static BottleneckSummary empty() {
        return BottleneckSummary.builder()
                .criticalCount(0)
                .warningCount(0)
                .infoCount(0)
                .okCount(0)
                .build();
    }
}
