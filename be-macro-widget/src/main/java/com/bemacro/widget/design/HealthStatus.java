package com.bemacro.widget.design;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Health status indicators for widgets.
 * Colors are returned to frontend for consistent styling.
 */
@Getter
@RequiredArgsConstructor
public enum HealthStatus {

    EXCELLENT("EXCELLENT", "#10B981", "#ECFDF5", "#065F46", "Excellent performance"),
    GOOD("GOOD", "#22C55E", "#F0FDF4", "#166534", "Meeting targets"),
    WARNING("WARNING", "#F59E0B", "#FFFBEB", "#92400E", "Needs attention"),
    CRITICAL("CRITICAL", "#EF4444", "#FEF2F2", "#991B1B", "Immediate action required"),
    NEEDS_WORK("NEEDS_WORK", "#F97316", "#FFF7ED", "#9A3412", "Below expectations"),
    UNKNOWN("UNKNOWN", "#6B7280", "#F9FAFB", "#374151", "Insufficient data");

    private final String code;
    private final String mainColor;
    private final String backgroundColor;
    private final String textColor;
    private final String description;

    /**
     * Get health status from string code.
     */
    public static HealthStatus fromCode(String code) {
        if (code == null) return UNKNOWN;
        for (HealthStatus status : values()) {
            if (status.code.equalsIgnoreCase(code)) {
                return status;
            }
        }
        return UNKNOWN;
    }

    /**
     * Determine health status from a 0-100 score.
     */
    public static HealthStatus fromScore(int score) {
        if (score >= 85) return EXCELLENT;
        if (score >= 70) return GOOD;
        if (score >= 50) return WARNING;
        return CRITICAL;
    }

    /**
     * Determine health status from percentage with custom thresholds.
     */
    public static HealthStatus fromPercentage(double percentage, double goodThreshold, double warningThreshold) {
        if (percentage >= goodThreshold) return GOOD;
        if (percentage >= warningThreshold) return WARNING;
        return CRITICAL;
    }
}
