package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

/**
 * Commit drill-down response DTO.
 *
 * @author Ömer Karabaş
 */
@Builder
public record CommitDrillDownDto(
        // Aggregate info
        String metricName,
        int totalCommits,
        WorkTypeBreakdown aggregatedWorkType,
        
        // Paginated items
        List<CommitMetricItem> items,
        int totalItems,
        int page,
        int size
) {
    @Builder
    public record CommitMetricItem(
            String sha,
            String shortSha,
            String message,
            String authorEmail,
            String authorName,
            Instant authorDate,
            
            // Metrics
            WorkTypeBreakdown workType,
            double contributionScore,
            int totalAdditions,
            int totalDeletions,
            int filesChanged,
            
            // PR link (if any)
            Integer linkedPrNumber,
            String linkedPrTitle
    ) {}
}
