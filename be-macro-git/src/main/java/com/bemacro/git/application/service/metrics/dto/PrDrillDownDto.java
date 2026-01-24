package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.model.PullRequestState;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * PR drill-down response DTO.
 *
 * @author Ömer Karabaş
 */
@Builder
public record PrDrillDownDto(
        // Aggregate info
        String metricName,
        double aggregateValue,
        Double targetValue,
        String status, // GOOD, WARNING, CRITICAL
        Distribution distribution,
        
        // Paginated items
        List<PrMetricItem> items,
        int totalItems,
        int page,
        int size
) {
    @Builder
    public record Distribution(
            int belowTarget,
            int atTarget,
            int aboveTarget
    ) {}

    @Builder
    public record PrMetricItem(
            UUID id,
            int number,
            String title,
            String author,
            PullRequestState state,
            Instant createdAt,
            Instant mergedAt,
            
            // Metric-specific value
            Double metricValue,
            String metricStatus, // GOOD, WARNING, CRITICAL
            
            // Additional context
            PrSizeCategory sizeCategory,
            int reviewRounds,
            CycleTimeBreakdown cycleTime,
            WorkTypeBreakdown workType,
            int commitCount,
            int totalLines
    ) {}
}
