package com.bemacro.bottleneck.application.dto.widget;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data for displaying a bottleneck rule formula.
 * Shows the metric type, operator, threshold, and actual value comparison.
 *
 * Example: "pickupTimeHours > 24" with actual value 48.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FormulaDisplayData {

    /**
     * The metric type code (e.g., "pickupTimeHours", "reviewerChanges").
     */
    private String metricType;

    /**
     * Human-readable metric name (e.g., "Pickup Time", "Reviewer Changes").
     */
    private String metricDisplayName;

    /**
     * The comparison operator symbol (e.g., ">", ">=", "<", "<=", "==", "!=").
     */
    private String operator;

    /**
     * The threshold value that triggers the bottleneck.
     */
    private double threshold;

    /**
     * The actual measured value.
     */
    private double actualValue;

    /**
     * The formatted formula string (e.g., "pickupTimeHours > 24").
     */
    private String formattedFormula;

    /**
     * Human-readable description (e.g., "Pickup time exceeds 24 hours").
     */
    private String humanReadable;

    /**
     * The unit of measurement (e.g., "hours", "count", "days").
     */
    private String unit;

    /**
     * Whether the condition is currently triggered.
     */
    private boolean triggered;

    /**
     * Create a FormulaDisplayData from basic rule information.
     *
     * @param metricType The metric type code
     * @param operatorSymbol The operator symbol (e.g., ">")
     * @param threshold The threshold value
     * @param actualValue The actual measured value
     * @return A FormulaDisplayData instance
     */
    public static FormulaDisplayData create(
            String metricType,
            String operatorSymbol,
            double threshold,
            double actualValue) {

        String formula = String.format("%s %s %.1f", metricType, operatorSymbol, threshold);
        boolean triggered = evaluateCondition(operatorSymbol, actualValue, threshold);

        return FormulaDisplayData.builder()
            .metricType(metricType)
            .operator(operatorSymbol)
            .threshold(threshold)
            .actualValue(actualValue)
            .formattedFormula(formula)
            .triggered(triggered)
            .build();
    }

    private static boolean evaluateCondition(String operator, double actual, double threshold) {
        return switch (operator) {
            case ">" -> actual > threshold;
            case ">=" -> actual >= threshold;
            case "<" -> actual < threshold;
            case "<=" -> actual <= threshold;
            case "==" -> actual == threshold;
            case "!=" -> actual != threshold;
            default -> false;
        };
    }
}
