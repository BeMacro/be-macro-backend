package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the Review Participation Summary widget.
 * Shows review participation metrics: reviewers per PR, first pass approval rate.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewParticipationData implements WidgetData {

    // Total counts
    private int totalPrs;
    private int totalReviews;
    private int totalReviewers;

    // Participation metrics
    private double avgReviewersPerPr;
    private double firstPassApprovalRate;
    private double reviewCoverage; // % of PRs with at least one review
    private double avgReviewRounds;

    // Review counts by state
    private int approvedCount;
    private int changesRequestedCount;
    private int commentedCount;

    // Trend comparison
    private TrendDirection trend;
    private Double previousFirstPassApprovalRate;
    private Double changePercentage;

    // Benchmark values
    private double benchmarkReviewersPerPr; // Elite: > 2
    private double benchmarkFirstPassRate;  // Elite: > 80%

    // Health status
    private String healthStatus; // GOOD, WARNING, CRITICAL
}
