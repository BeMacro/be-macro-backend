package com.bemacro.widget.math;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import com.bemacro.widget.domain.TrendDirection;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.collections4.MapUtils;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Utility service for common statistical calculations used in widgets.
 * Ensures consistent math across all modules.
 */
@Component
public class StatisticsCalculator {

    /**
     * Calculates the arithmetic mean of a list of numbers.
     *
     * @param values List of numbers
     * @return The mean value, or 0.0 if empty
     */
    public double calculateMean(List<? extends Number> values) {
        if (CollectionUtils.isEmpty(values)) {
            return 0.0;
        }
        return values.stream()
                .filter(Objects::nonNull)
                .mapToDouble(Number::doubleValue)
                .average()
                .orElse(0.0);
    }

    /**
     * Calculates the median of a list of numbers.
     *
     * @param values List of numbers
     * @return The median value, or 0.0 if empty
     */
    public double calculateMedian(List<? extends Number> values) {
        if (CollectionUtils.isEmpty(values)) {
            return 0.0;
        }

        List<Double> sorted = values.stream()
                .filter(Objects::nonNull)
                .map(Number::doubleValue)
                .sorted()
                .collect(Collectors.toList());

        int size = sorted.size();
        if (size % 2 == 0) {
            return (sorted.get(size / 2 - 1) + sorted.get(size / 2)) / 2.0;
        } else {
            return sorted.get(size / 2);
        }
    }

    /**
     * Calculates the weighted average.
     *
     * @param valueWeightPairs Map where key is the value and value is the weight
     * @return The weighted average, or 0.0 if empty or total weight is 0
     */
    public double calculateWeightedAverage(Map<? extends Number, Double> valueWeightPairs) {
        if (MapUtils.isEmpty(valueWeightPairs)) {
            return 0.0;
        }

        double totalValue = 0.0;
        double totalWeight = 0.0;

        for (Map.Entry<? extends Number, Double> entry : valueWeightPairs.entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                totalValue += entry.getKey().doubleValue() * entry.getValue();
                totalWeight += entry.getValue();
            }
        }

        return totalWeight == 0 ? 0.0 : totalValue / totalWeight;
    }

    /**
     * Calculates a specific percentile (e.g., 90th percentile).
     *
     * @param values     List of numbers
     * @param percentile The percentile to calculate (0-100)
     * @return The value at the percentile, or 0.0 if empty
     */
    public double calculatePercentile(List<? extends Number> values, double percentile) {
        if (CollectionUtils.isEmpty(values)) {
            return 0.0;
        }
        Assert.isTrue(percentile >= 0 && percentile <= 100, ErrorCode.VALIDATION_ERROR, "error.percentileOutOfRange", percentile);

        List<Double> sorted = values.stream()
                .filter(Objects::nonNull)
                .map(Number::doubleValue)
                .sorted()
                .collect(Collectors.toList());

        int index = (int) Math.ceil((percentile / 100) * sorted.size()) - 1;
        return sorted.get(Math.max(0, index));
    }

    /**
     * Calculates the percentage change (trend) between two values.
     *
     * @param current  The current value
     * @param previous The previous value
     * @return The percentage change. Returns 100.0 if previous is 0 and current > 0.
     */
    public double calculateTrend(double current, double previous) {
        if (previous == 0) {
            return current == 0 ? 0.0 : 100.0;
        }
        return ((current - previous) / previous) * 100.0;
    }

    /**
     * Determines the direction of the trend based on the change value.
     *
     * @param change The calculated change (absolute or percentage)
     * @return INCREASED if positive, DECREASED if negative, STABLE if 0.
     */
    public TrendDirection calculateTrendDirection(double change) {
        if (Math.abs(change) < 0.0001) { // Epsilon for double comparison
            return TrendDirection.STABLE;
        }
        return change > 0 ? TrendDirection.INCREASED : TrendDirection.DECREASED;
    }
}
