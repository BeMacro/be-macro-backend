package com.bemacro.settings.domain.valueobject;

/**
 * Types of metrics that can be measured and evaluated in rules.
 */
public enum MetricType {
    // PR Metrics
    PR_SIZE_LINES("PR Size (Lines)", "Total lines changed in PR"),
    PR_PICKUP_HOURS("Time to First Review", "Hours until first review"),
    PR_MERGE_HOURS("Time to Merge", "Hours from creation to merge"),
    PR_REVIEW_ROUNDS("Review Rounds", "Number of review iterations"),
    PR_INACTIVE_DAYS("Inactive Days", "Days since last activity"),
    
    // Commit Metrics
    COMMIT_CHURN_PERCENT("Churn Percentage", "Percentage of churn in commit"),
    COMMIT_LINES("Commit Size", "Total lines changed in commit"),
    FILE_CHANGE_COUNT("File Changes", "Number of times file was modified"),
    FILE_CHURN_PERCENT("File Churn", "Churn percentage for specific file");

    private final String displayName;
    private final String description;

    MetricType(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public boolean isPrMetric() {
        return name().startsWith("PR_");
    }

    public boolean isCommitMetric() {
        return name().startsWith("COMMIT_") || name().startsWith("FILE_");
    }
}
