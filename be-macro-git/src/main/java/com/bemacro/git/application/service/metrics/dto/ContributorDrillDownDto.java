package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.Builder;

import java.util.List;

/**
 * Contributor drill-down DTO.
 *
 * @author Ömer Karabaş
 */
@Builder
public record ContributorDrillDownDto(
        List<ContributorDetail> contributors,
        int totalContributors,
        int page,
        int size
) {
    @Builder
    public record ContributorDetail(
            String email,
            String name,
            String avatarUrl,
            
            // Activity
            int commitCount,
            int prCount,
            int reviewCount,
            int activeDays,
            
            // Metrics
            double contributionScore,
            WorkTypeBreakdown workTypeBreakdown,
            double avgCommitSize,
            
            // PR metrics
            double avgPrSize,
            double avgTimeToMerge,
            double avgReviewRounds,
            
            // Ranking
            int rank,
            double percentile
    ) {}
}
