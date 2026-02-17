package com.bemacro.git.application.service.bottleneck.dto;

/**
 * Categories for grouping bottlenecks in the UI.
 * Each category represents a logical grouping of related bottleneck types.
 */
public enum BottleneckCategory {

    // ========== PR Categories ==========

    /**
     * PR Health: Time and size related bottlenecks.
     * Includes cycle time, PR size, and activity metrics.
     */
    PR_HEALTH("PR Health", "prHealth", "PR size, cycle time, and activity metrics"),

    /**
     * Review Quality: Review process related bottlenecks.
     * Includes reviewer assignment, review depth, and feedback quality.
     */
    REVIEW_QUALITY("Review Quality", "reviewQuality", "Review process and feedback quality"),

    /**
     * Team Collaboration: Team dynamics and collaboration patterns.
     * Includes cross-team review, pair programming, and knowledge sharing.
     */
    TEAM_COLLABORATION("Team Collaboration", "teamCollaboration", "Team dynamics and collaboration patterns"),

    // ========== Commit Categories ==========

    /**
     * Code Quality: Code-level quality metrics.
     * Includes commit size, churn, and message quality.
     */
    CODE_QUALITY("Code Quality", "codeQuality", "Commit size, churn, and code patterns"),

    /**
     * Developer Wellbeing: Work-life balance indicators.
     * Includes after-hours work, weekend work, and continuous work.
     */
    DEVELOPER_WELLBEING("Developer Wellbeing", "developerWellbeing", "Work-life balance indicators"),

    /**
     * Knowledge Distribution: Code ownership and knowledge sharing.
     * Includes knowledge islands, low ownership, and bus factor risks.
     */
    KNOWLEDGE_DISTRIBUTION("Knowledge Distribution", "knowledgeDistribution", "Code ownership and knowledge sharing");

    private final String displayName;
    private final String code;
    private final String description;

    BottleneckCategory(String displayName, String code, String description) {
        this.displayName = displayName;
        this.code = code;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Returns the message key for i18n title.
     */
    public String getTitleKey() {
        return "bottleneck.category." + code + ".title";
    }

    /**
     * Returns the message key for i18n description.
     */
    public String getDescriptionKey() {
        return "bottleneck.category." + code + ".description";
    }

    /**
     * Check if this is a PR-related category.
     */
    public boolean isPrCategory() {
        return this == PR_HEALTH || this == REVIEW_QUALITY || this == TEAM_COLLABORATION;
    }

    /**
     * Check if this is a commit-related category.
     */
    public boolean isCommitCategory() {
        return this == CODE_QUALITY || this == DEVELOPER_WELLBEING || this == KNOWLEDGE_DISTRIBUTION;
    }
}
