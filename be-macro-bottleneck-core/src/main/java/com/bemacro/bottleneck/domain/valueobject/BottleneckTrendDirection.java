package com.bemacro.bottleneck.domain.valueobject;

/**
 * Trend direction specific to bottleneck metrics.
 * Unlike generic TrendDirection, this enum is semantically correct for bottlenecks
 * where fewer bottlenecks = improvement.
 */
public enum BottleneckTrendDirection {

    /**
     * Bottleneck count decreased compared to previous period.
     * This is good - the situation improved.
     */
    IMPROVED,

    /**
     * Bottleneck count increased compared to previous period.
     * This is bad - the situation degraded.
     */
    DEGRADED,

    /**
     * Bottleneck count stayed roughly the same.
     * Considered stable if change is less than 10% or absolute change < 2.
     */
    STABLE;

    /**
     * Determine trend direction based on current and previous counts.
     *
     * @param current Current period count
     * @param previous Previous period count
     * @return IMPROVED if decreased, DEGRADED if increased, STABLE if unchanged
     */
    public static BottleneckTrendDirection determine(int current, int previous) {
        int change = current - previous;

        // Consider stable if change is minimal (less than 2 or less than 10%)
        if (Math.abs(change) < 2) {
            return STABLE;
        }

        double percentageChange = previous == 0 ? 100.0 : (Math.abs(change) * 100.0 / previous);
        if (percentageChange < 10.0) {
            return STABLE;
        }

        return change < 0 ? IMPROVED : DEGRADED;
    }
}
