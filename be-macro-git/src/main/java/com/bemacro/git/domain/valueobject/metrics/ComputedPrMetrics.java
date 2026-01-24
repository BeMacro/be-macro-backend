package com.bemacro.git.domain.valueobject.metrics;

import lombok.Builder;

import java.time.Instant;

/**
 * Pre-computed metrics for a Pull Request.
 * Calculated after sync and stored with the PR for fast retrieval.
 *
 * @author Ömer Karabaş
 */
@Builder
public record ComputedPrMetrics(
        CycleTimeBreakdown cycleTimeBreakdown,
        PrSizeCategory sizeCategory,
        int reviewRounds,
        int totalComments,
        int totalAdditions,
        int totalDeletions,
        int filesChanged,
        int commitCount,
        boolean firstPassApproval,
        WorkTypeBreakdown aggregatedWorkType,
        double contributionScore,
        Instant calculatedAt
) {
    /**
     * Creates empty metrics (not yet calculated).
     */
    public static ComputedPrMetrics empty() {
        return ComputedPrMetrics.builder()
                .cycleTimeBreakdown(CycleTimeBreakdown.empty())
                .sizeCategory(PrSizeCategory.SMALL)
                .reviewRounds(0)
                .totalComments(0)
                .totalAdditions(0)
                .totalDeletions(0)
                .filesChanged(0)
                .commitCount(0)
                .firstPassApproval(false)
                .aggregatedWorkType(WorkTypeBreakdown.empty())
                .contributionScore(0.0)
                .calculatedAt(null)
                .build();
    }

    /**
     * Total lines changed.
     */
    public int totalLinesChanged() {
        return totalAdditions + totalDeletions;
    }

    /**
     * Net lines changed.
     */
    public int netLinesChanged() {
        return totalAdditions - totalDeletions;
    }

    /**
     * Time to merge in hours (convenience method).
     */
    public Double timeToMergeHours() {
        return cycleTimeBreakdown != null ? cycleTimeBreakdown.totalHours() : null;
    }

    /**
     * Time to first review in hours (convenience method).
     */
    public Double timeToFirstReviewHours() {
        return cycleTimeBreakdown != null ? cycleTimeBreakdown.pickupHours() : null;
    }

    /**
     * Checks if PR size is problematic.
     */
    public boolean isOversized() {
        return sizeCategory != null && sizeCategory.isOversized();
    }

    /**
     * Checks if review process had issues (multiple rounds).
     */
    public boolean hadReviewIssues() {
        return reviewRounds > 2;
    }
}
