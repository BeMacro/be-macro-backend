package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the Cycle Time Chart widget.
 * Shows average time spent in each phase: Pickup, Review, Merge.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CycleTimeChartData implements WidgetData {

    // Total PR count used for calculation
    private int prCount;

    // Average times in hours
    private double avgPickupHours;
    private double avgReviewHours;
    private double avgMergeHours;
    private double avgTotalHours;

    // Median times (more resistant to outliers)
    private Double medianPickupHours;
    private Double medianReviewHours;
    private Double medianMergeHours;
    private Double medianTotalHours;

    // P90 values (90th percentile)
    private Double p90PickupHours;
    private Double p90ReviewHours;
    private Double p90MergeHours;
    private Double p90TotalHours;

    // Previous period comparison
    private Double previousAvgTotalHours;
    private Double changePercentage;
    private TrendDirection trend;

    // Health status
    private String healthStatus; // GOOD, WARNING, CRITICAL

    // Benchmark values (Industry Standards)
    private double eliteBenchmarkHours;  // Elite: < 26 hours
    private double goodBenchmarkHours;   // Good: < 72 hours

    // Phase percentages (for stacked bar visualization)
    private double pickupPercentage;
    private double reviewPercentage;
    private double mergePercentage;
}
