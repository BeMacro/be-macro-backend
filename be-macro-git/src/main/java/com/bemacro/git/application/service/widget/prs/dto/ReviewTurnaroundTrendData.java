package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the Review Turnaround Trend widget.
 * Shows trend of pickup time and review time over the selected period.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewTurnaroundTrendData implements WidgetData {

    // Time series data points
    private List<TurnaroundDataPoint> dataPoints;

    // Overall averages for the period
    private double overallAvgPickupHours;
    private double overallAvgReviewHours;
    private double overallAvgTotalHours;

    // P90 values
    private Double p90PickupHours;
    private Double p90ReviewHours;

    // Trend indicators
    private TrendDirection pickupTrend;  // IMPROVING if decreasing
    private TrendDirection reviewTrend;  // IMPROVING if decreasing

    // Benchmark values
    private double benchmarkPickupHours;  // Elite: < 8h
    private double benchmarkReviewHours;  // Elite: < 24h

    // Period granularity
    private String granularity; // DAILY, WEEKLY

    // Total PRs analyzed
    private int totalPrs;

    /**
     * Single data point in the time series.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TurnaroundDataPoint {
        private String periodLabel;
        private String periodStart;
        private double avgPickupHours;
        private double avgReviewHours;
        private int prCount; // Number of PRs in this period
    }
}
