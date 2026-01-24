package com.bemacro.git.domain.valueobject.metrics;

import lombok.Builder;

import java.time.Instant;

/**
 * Pre-computed metrics for a commit.
 * Calculated after sync and stored with the commit for fast retrieval.
 * 
 * Includes config hash to track which configuration was used for calculation.
 * If config changes, commits with different hash need recalculation.
 *
 * @author Ömer Karabaş
 */
@Builder
public record ComputedCommitMetrics(
        WorkTypeBreakdown workTypeBreakdown,
        double contributionScore,
        int totalAdditions,
        int totalDeletions,
        int filesChanged,
        String configHash,
        Instant calculatedAt
) {
    /**
     * Creates empty metrics (not yet calculated).
     */
    public static ComputedCommitMetrics empty() {
        return ComputedCommitMetrics.builder()
                .workTypeBreakdown(WorkTypeBreakdown.empty())
                .contributionScore(0.0)
                .totalAdditions(0)
                .totalDeletions(0)
                .filesChanged(0)
                .configHash(null)
                .calculatedAt(null)
                .build();
    }

    /**
     * Checks if metrics need recalculation based on config hash.
     */
    public boolean needsRecalculation(String currentConfigHash) {
        return configHash == null || !configHash.equals(currentConfigHash);
    }

    /**
     * Net lines changed (additions - deletions).
     */
    public int netLinesChanged() {
        return totalAdditions - totalDeletions;
    }

    /**
     * Total lines touched (additions + deletions).
     */
    public int totalLinesChanged() {
        return totalAdditions + totalDeletions;
    }
}
