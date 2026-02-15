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
    /** When non-null, indicates an error during detection; UI should show this instead of "All Clear". */
    private String errorMessage;
    /** Önceki dönem özeti (aynı uzunlukta, mevcut dönemden hemen önce). Karşılaştırma için. */
    private BottleneckSummary previousSummary;
    /** Önceki dönem etiketi (örn. "önceki 30 gün"). */
    private String previousPeriodLabel;
}
