package com.bemacro.bottleneck.application.dto.widget;

import com.bemacro.widget.domain.valueobject.TrendDirection;
import com.bemacro.widget.application.dto.response.WidgetData;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Widget data for a specific severity level with trend sparkline.
 * Request with severity filter (CRITICAL, WARNING, INFO) to get that severity's data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeveritySummaryWidgetData implements WidgetData {

    /**
     * The severity level this data is for.
     */
    private String severity;

    /**
     * Current period data.
     */
    private PeriodData current;

    /**
     * Previous period data (for comparison).
     */
    private PeriodData previous;

    /**
     * Comparison metrics.
     */
    private Comparison comparison;

    /**
     * Trend data for sparkline visualization.
     */
    private List<TrendPoint> trend;

    /**
     * Period data with count and bottleneck breakdown.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PeriodData {
        /**
         * Total count of bottleneck types in this severity.
         */
        private int count;

        /**
         * List of bottleneck types detected.
         */
        private List<BottleneckEntry> bottlenecks;
    }

    /**
     * Comparison data between periods.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Comparison {
        /**
         * Count change percentage.
         */
        private double changePercent;

        /**
         * Direction: INCREASED (more bottlenecks = bad), DECREASED (less = good), STABLE.
         */
        private TrendDirection direction;
    }

    /**
     * Single point in the trend sparkline.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TrendPoint {
        /**
         * Date label (e.g., "2026-02-01").
         */
        private String date;

        /**
         * Count of bottleneck types on this date.
         */
        private int count;

        /**
         * Bottlenecks detected on this date (for tooltip).
         */
        private List<BottleneckEntry> bottlenecks;
    }

    /**
     * Single bottleneck entry.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BottleneckEntry {
        /**
         * Bottleneck type code (e.g., "SLOW_PICKUP").
         */
        private String typeCode;

        /**
         * Human-readable title (e.g., "Slow Pickup").
         */
        private String title;

        /**
         * Number of PRs/commits affected by this bottleneck.
         */
        private int affectedCount;
    }
}
