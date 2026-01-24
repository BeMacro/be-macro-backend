package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Represents a file affected by a bottleneck (e.g., hot file, high churn).
 */
@Data
@Builder
public class AffectedFileItem {
    private String path;
    private Integer changeCount;
    private String period;
    private Double churnPercent;
}
