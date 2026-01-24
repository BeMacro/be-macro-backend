package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.CycleTimeBreakdown;
import com.bemacro.git.domain.valueobject.metrics.PrSizeCategory;
import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import com.bemacro.integration.core.model.PullRequestState;
import com.bemacro.integration.core.model.ReviewState;
import lombok.Builder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Detailed PR DTO for drill-down view.
 *
 * @author Ömer Karabaş
 */
@Builder
public record PrDetailDto(
        // Basic info
        UUID id,
        int number,
        String title,
        String description,
        String author,
        String sourceBranch,
        String targetBranch,
        PullRequestState state,
        String webUrl,
        
        // Timestamps
        Instant createdAt,
        Instant mergedAt,
        Instant closedAt,
        
        // Cycle time
        CycleTimeBreakdown cycleTimeBreakdown,
        
        // Size metrics
        PrSizeCategory sizeCategory,
        int totalAdditions,
        int totalDeletions,
        int filesChanged,
        
        // Review metrics
        int reviewRounds,
        int totalComments,
        boolean firstPassApproval,
        List<ReviewRound> reviewHistory,
        
        // Work type (aggregated from commits)
        WorkTypeBreakdown workTypeBreakdown,
        double contributionScore,
        
        // Linked commits
        List<CommitDrillDownDto.CommitMetricItem> commits
) {
    @Builder
    public record ReviewRound(
            int roundNumber,
            Instant startedAt,
            String reviewer,
            ReviewState decision,
            String body,
            List<String> commitsAfter
    ) {}
}
