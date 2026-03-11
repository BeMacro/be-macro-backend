package com.bemacro.git.application.service.widget.prs.dto;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for the Open PRs Summary widget.
 * Shows count, average age, and oldest PR information.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OpenPrsSummaryData implements WidgetData {

    // Current open PR count
    private int openPrCount;
    // Previous period open PR count for comparison
    private Integer previousOpenPrCount;
    // Change from previous period
    private Double changePercentage;
    private TrendDirection trend;

    // Average age of open PRs (in hours)
    private double avgAgeHours;
    // Previous period avg age for comparison
    private Double previousAvgAgeHours;

    // Oldest open PR details
    private String oldestPrTitle;
    private Integer oldestPrNumber;
    private String oldestPrUrl;
    private double oldestPrAgeHours;
    private String oldestPrAuthor;

    // Stale PRs (open > threshold days)
    private int stalePrCount;
    private int staleThresholdDays;

    // Draft PRs
    private int draftPrCount;

    // Benchmark status
    private String healthStatus; // GOOD, WARNING, CRITICAL
}
