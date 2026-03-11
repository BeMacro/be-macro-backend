package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the First Pass Approval Distribution widget.
 * Shows distribution of PRs approved on first pass vs requiring changes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewFirstPassData implements WidgetData {

    // Total PRs (with at least one review)
    private int totalPrsReviewed;

    // First pass approved
    private int firstPassApprovedCount;
    private double firstPassApprovedPercentage;

    // Required changes (at least one CHANGES_REQUESTED)
    private int changesRequestedCount;
    private double changesRequestedPercentage;

    // PRs without reviews (for context)
    private int noReviewCount;

    // Trend comparison
    private TrendDirection trend;
    private Double previousFirstPassRate;
    private Double changePercentage;

    // Benchmark
    private double benchmarkFirstPassRate; // Elite: > 80%

    // Health status
    private String healthStatus; // GOOD (>80%), WARNING (60-80%), CRITICAL (<60%)
}
