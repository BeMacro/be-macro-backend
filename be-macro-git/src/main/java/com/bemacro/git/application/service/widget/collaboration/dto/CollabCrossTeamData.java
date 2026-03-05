package com.bemacro.git.application.service.widget.collaboration.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Cross-Team Reviews widget.
 * Shows rate of PRs reviewed by members outside the author's team.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CollabCrossTeamData implements WidgetData {

    // Total PRs with at least one review
    private int totalPrsWithReview;

    // Cross-team review counts
    private int crossTeamReviewCount;   // PRs with at least one cross-team reviewer
    private int sameTeamOnlyCount;      // PRs with only same-team reviewers
    private int noReviewCount;          // PRs without any reviews

    // Rates
    private double crossTeamRate;       // % of reviewed PRs with cross-team review
    private double sameTeamOnlyRate;    // % of reviewed PRs with only same-team review

    // Trend
    private TrendDirection trend;
    private Double previousCrossTeamRate;
    private Double changePercentage;

    // Trend sparkline data
    private List<Integer> trendData;

    // Benchmark
    private double benchmarkCrossTeamRate; // Elite: > 20%

    // Health status
    private String healthStatus; // GOOD (>20%), WARNING (10-20%), CRITICAL (<10%)

    // Team breakdown (optional)
    private int uniqueTeamsCount;
}
