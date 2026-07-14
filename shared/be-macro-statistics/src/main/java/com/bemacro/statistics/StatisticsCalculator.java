package com.bemacro.statistics;

import com.bemacro.exception.Assert;
import com.bemacro.exception.ErrorCode;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

/**
 * Utility service for common statistical calculations.
 * Ensures consistent math across all modules.
 */
@Component
public class
StatisticsCalculator {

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
                .toList();

        int size = sorted.size();
        if (size == 0) {
            return 0.0;
        }
        if (size % 2 == 0) {
            return (sorted.get(size / 2 - 1) + sorted.get(size / 2)) / 2.0;
        } else {
            return sorted.get(size / 2);
        }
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
                .toList();

        if (sorted.isEmpty()) {
            return 0.0;
        }
        int index = (int) Math.ceil((percentile / 100) * sorted.size()) - 1;
        return sorted.get(Math.max(0, index));
    }

}
