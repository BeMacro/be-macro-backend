package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the PR Size Distribution widget.
 * Shows distribution of PRs by size category (Small, Medium, Large, XLarge).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PrSizeDistributionData implements WidgetData {

    // Total PR count for the period
    private int totalPrCount;

    // Count by size category
    private int smallCount;
    private int mediumCount;
    private int largeCount;
    private int xlargeCount;

    // Percentage by size category
    private double smallPercentage;
    private double mediumPercentage;
    private double largePercentage;
    private double xlargePercentage;

    // Oversized percentage (Large + XLarge)
    private double oversizedPercentage;

    // Trend compared to previous period
    private TrendDirection trend;
    private Double oversizedChangePercentage;

    // Health status based on distribution
    private String healthStatus; // GOOD, WARNING, CRITICAL

    // Benchmark info
    private double benchmarkOversizedThreshold; // Industry recommends < 25% oversized
}
