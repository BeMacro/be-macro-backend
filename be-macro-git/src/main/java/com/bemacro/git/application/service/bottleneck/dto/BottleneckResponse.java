package com.bemacro.git.application.service.bottleneck.dto;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * Response DTO for bottleneck detection endpoint.
 * Supports both flat lists (backward compatibility) and category-grouped views.
 */
@Data
@Builder
public class BottleneckResponse {
    private BottleneckSummary summary;

    // ========== Legacy flat lists (backward compatibility) ==========
    private List<BottleneckItem> prBottlenecks;
    private List<BottleneckItem> commitBottlenecks;
    private List<OkStatus> okStatuses;

    // ========== New category-grouped structure ==========

    /**
     * PR bottlenecks grouped by category.
     * Keys: prHealth, reviewQuality, teamCollaboration
     */
    private Map<String, CategoryBottleneckGroup> prCategories;

    /**
     * Commit bottlenecks grouped by category.
     * Keys: codeQuality, developerWellbeing, knowledgeDistribution
     */
    private Map<String, CategoryBottleneckGroup> commitCategories;

    // ========== Error handling ==========

    /** When non-null, indicates an error during detection; UI should show this instead of "All Clear". */
    private String errorMessage;

    // ========== Period comparison ==========

    /** Önceki dönem özeti (aynı uzunlukta, mevcut dönemden hemen önce). Karşılaştırma için. */
    private BottleneckSummary previousSummary;
    /** Önceki dönem etiketi (örn. "önceki 30 gün"). */
    private String previousPeriodLabel;
}
