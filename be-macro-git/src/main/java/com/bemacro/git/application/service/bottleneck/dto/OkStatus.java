package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

/**
 * Represents a bottleneck type that has no issues detected.
 */
@Data
@Builder
public class OkStatus {
    private BottleneckType type;
    private String title;
}
