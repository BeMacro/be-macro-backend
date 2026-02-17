package com.bemacro.git.application.service.bottleneck.dto;

/**
 * Types of bottlenecks that can be detected in development analysis.
 * Title and description are resolved via i18n (MessageSource).
 * Message keys: bottleneck.{name}.title and bottleneck.{name}.description
 */
public enum BottleneckType {

    // ========== PR Health (Time + Size) ==========
    SLOW_PICKUP(BottleneckCategory.PR_HEALTH, "PR"),
    LONG_REVIEW(BottleneckCategory.PR_HEALTH, "PR"),
    STALE_PR(BottleneckCategory.PR_HEALTH, "PR"),
    SLOW_AUTHOR_RESPONSE(BottleneckCategory.PR_HEALTH, "PR"),
    OVERSIZED_PR(BottleneckCategory.PR_HEALTH, "PR"),
    TOO_MANY_FILES(BottleneckCategory.PR_HEALTH, "PR"),
    PING_PONG(BottleneckCategory.PR_HEALTH, "PR"),

    // ========== Review Quality ==========
    NO_REVIEWER(BottleneckCategory.REVIEW_QUALITY, "PR"),
    SINGLE_REVIEWER(BottleneckCategory.REVIEW_QUALITY, "PR"),
    RUBBER_STAMP(BottleneckCategory.REVIEW_QUALITY, "PR"),
    QUICK_MERGE(BottleneckCategory.REVIEW_QUALITY, "PR"),
    UNRESOLVED_THREADS(BottleneckCategory.REVIEW_QUALITY, "PR"),
    HIGH_REWORK(BottleneckCategory.REVIEW_QUALITY, "PR"),
    REVIEWER_OVERLOAD(BottleneckCategory.REVIEW_QUALITY, "PR"),

    // ========== Team Collaboration ==========
    SELF_MERGE(BottleneckCategory.TEAM_COLLABORATION, "PR"),
    NO_CROSS_TEAM_REVIEW(BottleneckCategory.TEAM_COLLABORATION, "PR"),

    // ========== Code Quality (Commit) ==========
    HIGH_CHURN(BottleneckCategory.CODE_QUALITY, "COMMIT"),
    LARGE_COMMITS(BottleneckCategory.CODE_QUALITY, "COMMIT"),
    HOT_FILES(BottleneckCategory.CODE_QUALITY, "FILE"),
    POOR_COMMIT_MSG(BottleneckCategory.CODE_QUALITY, "COMMIT"),
    FIXUP_COMMITS(BottleneckCategory.CODE_QUALITY, "COMMIT"),

    // ========== Developer Wellbeing ==========
    AFTER_HOURS(BottleneckCategory.DEVELOPER_WELLBEING, "COMMIT"),
    WEEKEND_WORK(BottleneckCategory.DEVELOPER_WELLBEING, "COMMIT"),
    CONTINUOUS_WORK(BottleneckCategory.DEVELOPER_WELLBEING, "COMMIT"),

    // ========== Knowledge Distribution ==========
    KNOWLEDGE_ISLAND(BottleneckCategory.KNOWLEDGE_DISTRIBUTION, "FILE"),
    LOW_OWNERSHIP(BottleneckCategory.KNOWLEDGE_DISTRIBUTION, "FILE"),
    FORMER_CONTRIBUTOR(BottleneckCategory.KNOWLEDGE_DISTRIBUTION, "FILE");

    private final BottleneckCategory category;
    private final String subjectType;

    BottleneckType(BottleneckCategory category, String subjectType) {
        this.category = category;
        this.subjectType = subjectType;
    }

    public BottleneckCategory getCategory() {
        return category;
    }

    public String getSubjectType() {
        return subjectType;
    }

    /**
     * Returns the message key for title.
     * Example: SLOW_PICKUP -> "bottleneck.SLOW_PICKUP.title"
     */
    public String getTitleKey() {
        return "bottleneck." + name() + ".title";
    }

    /**
     * Returns the message key for description.
     * Example: SLOW_PICKUP -> "bottleneck.SLOW_PICKUP.description"
     */
    public String getDescriptionKey() {
        return "bottleneck." + name() + ".description";
    }

    public boolean isPrBottleneck() {
        return category.isPrCategory();
    }

    public boolean isCommitBottleneck() {
        return category.isCommitCategory();
    }
}
