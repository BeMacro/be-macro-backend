package com.bemacro.git.application.service.metrics.dto;

import com.bemacro.git.domain.valueobject.metrics.WorkTypeBreakdown;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Overview metrics DTO for the analysis detail page.
 *
 * @author Ömer Karabaş
 */
@Builder
public record OverviewMetricsDto(
        // PR Metrics
        PrMetricsSummary prMetrics,
        
        // Commit Metrics
        CommitMetricsSummary commitMetrics,
        
        // Work Type Distribution
        WorkTypeDistribution workTypeDistribution,
        
        // Activity Trend
        List<ActivityTrendPoint> activityTrend,
        
        // Top Contributors
        List<ContributorSummary> topContributors,
        
        // Metadata
        LocalDate startDate,
        LocalDate endDate,
        boolean isRecalculating
) {
    @Builder
    public record PrMetricsSummary(
            double avgTimeToMergeHours,
            double avgTimeToFirstReviewHours,
            double avgReviewRounds,
            double firstPassApprovalRate,
            int prThroughput,
            double reviewCoverage,
            double reworkRate,
            Map<String, Double> sizeDistribution, // SMALL: 45%, MEDIUM: 35%, etc.
            int totalPrs
    ) {}

    @Builder
    public record CommitMetricsSummary(
            int totalCommits,
            double avgCommitsPerDay,
            int activeContributors,
            double avgCommitSize,
            int activeDays
    ) {}

    @Builder
    public record WorkTypeDistribution(
            double newWorkPercentage,
            double refactorPercentage,
            double churnPercentage,
            double helpOthersPercentage,
            int totalLines,
            WorkTypeBreakdown.WorkType dominantType
    ) {}

    @Builder
    public record ActivityTrendPoint(
            LocalDate date,
            int commits,
            int prsMerged,
            int prsOpened
    ) {}

    @Builder
    public record ContributorSummary(
            String email,
            String name,
            int commitCount,
            int prCount,
            double contributionScore,
            WorkTypeBreakdown.WorkType dominantWorkType,
            double dominantWorkTypePercentage
    ) {}
}
