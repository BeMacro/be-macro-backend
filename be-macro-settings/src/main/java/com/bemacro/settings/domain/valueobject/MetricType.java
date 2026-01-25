package com.bemacro.settings.domain.valueobject;

import com.bemacro.settings.domain.shared.BaseMetricType;

/**
 * Types of metrics for development analysis rules.
 * Part of the Development bounded context within Settings.
 */
public enum MetricType implements BaseMetricType {
    // ========== PR Metrics (Existing) ==========
    PR_SIZE_LINES("PR Size (Lines)", "Total lines changed in PR"),
    PR_PICKUP_HOURS("Time to First Review", "Hours until first review"),
    PR_MERGE_HOURS("Time to Merge", "Hours from creation to merge"),
    PR_REVIEW_ROUNDS("Review Rounds", "Number of review iterations"),
    PR_INACTIVE_DAYS("Inactive Days", "Days since last activity"),
    
    // ========== PR Quality Metrics (New) ==========
    PR_FILE_COUNT("Files Changed", "Number of files changed in PR"),
    PR_SELF_MERGE("Self Merge", "PR merged by author without review"),
    PR_REVIEWER_COUNT("Reviewer Count", "Number of reviewers on PR"),
    PR_REWORK_PERCENT("Rework Rate", "Percentage of PRs requiring major changes"),
    
    // ========== Review Quality Metrics (New) ==========
    PR_REVIEW_SECONDS("Review Duration", "Seconds spent reviewing before approval"),
    REVIEWER_PR_COUNT("Reviewer PR Load", "Number of PRs assigned to reviewer per week"),
    
    // ========== Commit Metrics (Existing) ==========
    COMMIT_CHURN_PERCENT("Churn Percentage", "Percentage of churn in commit"),
    COMMIT_LINES("Commit Size", "Total lines changed in commit"),
    FILE_CHANGE_COUNT("File Changes", "Number of times file was modified"),
    FILE_CHURN_PERCENT("File Churn", "Churn percentage for specific file"),
    
    // ========== Commit Quality Metrics (New) ==========
    COMMIT_MESSAGE_LENGTH("Message Length", "Commit message character count"),
    COMMIT_FIXUP_PERCENT("Fixup Commits", "Percentage of fixup/wip commits"),
    
    // ========== Developer Wellbeing Metrics (New) ==========
    COMMIT_AFTER_HOURS_PERCENT("After-Hours Commits", "Percentage of commits outside work hours"),
    COMMIT_WEEKEND_PERCENT("Weekend Commits", "Percentage of commits on weekends"),
    WORK_CONSECUTIVE_DAYS("Consecutive Work Days", "Days worked without break"),
    
    // ========== Knowledge & Risk Metrics (New) ==========
    FILE_SINGLE_CONTRIBUTOR_PERCENT("Single Contributor", "Percentage of files known by only one person"),
    FILE_OWNERSHIP_SCORE("Ownership Score", "Code ownership distribution score"),
    FILE_FORMER_CONTRIBUTOR_PERCENT("Former Contributors", "Percentage of code by departed developers");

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
        return name().startsWith("PR_") || name().startsWith("REVIEWER_");
    }

    public boolean isCommitMetric() {
        return name().startsWith("COMMIT_") || name().startsWith("FILE_") || name().startsWith("WORK_");
    }
}
