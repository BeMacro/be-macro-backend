package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Data for the PR Activity Trend widget.
 * Shows trend of PRs opened, merged, and closed over time.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrActivityTrendData implements WidgetData {

    // Time series data points
    private List<ActivityDataPoint> dataPoints;

    // Summary totals for the period
    private int totalOpened;
    private int totalMerged;
    private int totalClosed;

    // Averages per period
    private double avgOpenedPerPeriod;
    private double avgMergedPerPeriod;
    private double avgClosedPerPeriod;

    // Trend compared to previous period
    private TrendDirection mergedTrend;
    private Double mergedChangePercentage;

    // Period granularity (DAILY, WEEKLY)
    private String granularity;

    /**
     * Single data point in the time series.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityDataPoint {
        // Period label (e.g., "Jan 1", "Week 1")
        private String periodLabel;

        // ISO date string for the start of period
        private String periodStart;

        // Counts for each activity type
        private int opened;
        private int merged;
        private int closed;
    }
}
