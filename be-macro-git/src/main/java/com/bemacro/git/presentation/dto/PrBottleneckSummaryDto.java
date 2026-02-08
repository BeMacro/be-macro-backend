package com.bemacro.git.presentation.dto;

import com.bemacro.git.application.service.bottleneck.dto.PrMetricItemDto;
import lombok.Data;

import java.util.List;

/**
 * Response DTO for PR bottleneck summary by analysis and date range.
 */
@Data
public class PrBottleneckSummaryDto {
    private Summary summary;
    private BottleneckDetail quickFix;
    private BottleneckDetail mergeConflicts;
    private BottleneckDetail highChurn;
    private BottleneckDetail largeCommits;
    private BottleneckDetail workTypeImbalance;
    private BottleneckDetail hotspots;

    @Data
    public static class Summary {
        private int quickFixCount;
        private int mergeConflictCount;
        private int highChurnCount;
        private int largeCommitsCount;
        private int workTypeImbalanceCount;
        private int hotspotPrCount;
        private int totalPrs;
    }

    @Data
    public static class BottleneckDetail {
        private int count;
        private List<String> prIds;
        private List<PrMetricItemDto> prs;
        private Double averageValue;
        private Double threshold;
    }
}
