package com.bemacro.widget.domain.valueobject;

/**
 * Health status indicators for widgets.
 */
public enum HealthStatus {

    EXCELLENT,
    GOOD,
    WARNING,
    CRITICAL,
    NEEDS_WORK,
    UNKNOWN;

    /**
     * Get health status from string code.
     */
    public static HealthStatus fromCode(String code) {
        if (code == null) return UNKNOWN;
        for (HealthStatus status : values()) {
            if (status.name().equalsIgnoreCase(code)) {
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
