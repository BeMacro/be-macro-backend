package com.bemacro.git.application.service.bottleneck.dto;

/**
 * Types of bottlenecks that can be detected in development analysis.
 */
public enum BottleneckType {
    // PR Bottlenecks
    SLOW_PICKUP("Slow Review Pickup", "PRs waiting too long for first review"),
    LONG_REVIEW("Long Review Time", "PRs taking too long to merge after review started"),
    OVERSIZED_PR("Oversized PRs", "PRs with too many lines of code"),
    PING_PONG("Review Ping-Pong", "PRs with excessive review rounds"),
    STALE_PR("Stale PRs", "PRs with no recent activity"),
    
    // Commit Bottlenecks
    HIGH_CHURN("High Churn", "Code being changed frequently in short time"),
    LARGE_COMMITS("Large Commits", "Commits with excessive changes"),
    HOT_FILES("Hot Files", "Files being modified too frequently");

    private final String title;
    private final String description;

    BottleneckType(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public boolean isPrBottleneck() {
        return this == SLOW_PICKUP || this == LONG_REVIEW || 
               this == OVERSIZED_PR || this == PING_PONG || this == STALE_PR;
    }

    public boolean isCommitBottleneck() {
        return this == HIGH_CHURN || this == LARGE_COMMITS || this == HOT_FILES;
    }
}
