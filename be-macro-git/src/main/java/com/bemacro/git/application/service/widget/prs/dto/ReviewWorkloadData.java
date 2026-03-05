package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Reviewer Workload Distribution widget.
 * Shows distribution of review workload across team members.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewWorkloadData implements WidgetData {

    // Reviewer list (sorted by review count descending)
    private List<ReviewerStats> reviewers;

    // Summary stats
    private int totalReviewers;
    private int totalReviews;
    private double avgReviewsPerReviewer;

    // Workload distribution metrics
    private double giniCoefficient; // 0-1, lower = more equal distribution
    private boolean isWorkloadBalanced; // true if gini < 0.5

    // Top N reviewers contribution
    private double topReviewerPercentage; // % of reviews by top reviewer
    private double top3ReviewersPercentage; // % of reviews by top 3 reviewers

    /**
     * Statistics for a single reviewer.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ReviewerStats {
        private String name;
        private String email;
        private int reviewCount;
        private double reviewPercentage;
        private int approvedCount;
        private int changesRequestedCount;
        private double approvalRate;
        private Double avgResponseHours; // Average time to submit review
    }
}
