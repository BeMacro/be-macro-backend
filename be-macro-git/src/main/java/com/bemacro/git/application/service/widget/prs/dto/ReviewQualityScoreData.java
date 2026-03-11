package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the Review Quality Score widget.
 * Composite score measuring overall review quality.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewQualityScoreData implements WidgetData {

    // Overall composite score (0-100)
    private int overallScore;

    // Component scores (0-100)
    private int participationScore;  // Based on reviewers per PR
    private int turnaroundScore;     // Based on pickup/review time
    private int firstPassScore;      // Based on first pass approval rate
    private int commentDepthScore;   // Based on substantive comments

    // Score weights (for transparency)
    private double participationWeight;
    private double turnaroundWeight;
    private double firstPassWeight;
    private double commentDepthWeight;

    // Trend comparison
    private TrendDirection trend;
    private Integer previousScore;
    private Integer scoreChange;

    // Health status
    private String healthStatus; // EXCELLENT (>85), GOOD (70-85), NEEDS_WORK (<70)

    // Input metrics (for context)
    private double avgReviewersPerPr;
    private double avgPickupHours;
    private double avgReviewHours;
    private double firstPassApprovalRate;
    private double avgCommentsPerPr;

    // Total PRs analyzed
    private int totalPrs;
}
