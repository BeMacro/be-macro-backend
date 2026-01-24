package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/**
 * Response DTO for bottleneck detection endpoint.
 */
@Data
@Builder
public class BottleneckResponse {
    private BottleneckSummary summary;
    private List<BottleneckItem> prBottlenecks;
    private List<BottleneckItem> commitBottlenecks;
    private List<OkStatus> okStatuses;
}
