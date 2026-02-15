package com.bemacro.git.application.service.bottleneck.dto;

/**
 * Types of bottlenecks that can be detected in development analysis.
 * Title and description are resolved via i18n (MessageSource).
 * Message keys: bottleneck.{name}.title and bottleneck.{name}.description
 */
public enum BottleneckType {
    // ========== PR Bottlenecks ==========
    SLOW_PICKUP,
    LONG_REVIEW,
    OVERSIZED_PR,
    PING_PONG,
    STALE_PR,
    
    // ========== PR Quality Bottlenecks ==========
    TOO_MANY_FILES,
    SELF_MERGE,
    NO_REVIEWER,
    HIGH_REWORK,
    
    // ========== Review Quality Bottlenecks ==========
    REVIEWER_OVERLOAD,
    RUBBER_STAMP,
    SINGLE_REVIEWER,
    QUICK_MERGE,
    NO_CROSS_TEAM_REVIEW,
    UNRESOLVED_THREADS,
    SLOW_AUTHOR_RESPONSE,
    
    // ========== Commit Bottlenecks ==========
    HIGH_CHURN,
    LARGE_COMMITS,
    HOT_FILES,
    
    // ========== Commit Quality Bottlenecks ==========
    POOR_COMMIT_MSG,
    FIXUP_COMMITS,
    
    // ========== Developer Wellbeing Bottlenecks ==========
    AFTER_HOURS,
    WEEKEND_WORK,
    CONTINUOUS_WORK,
    
    // ========== Knowledge & Risk Bottlenecks ==========
    KNOWLEDGE_ISLAND,
    LOW_OWNERSHIP,
    FORMER_CONTRIBUTOR;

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
        return this == SLOW_PICKUP || this == LONG_REVIEW ||
               this == OVERSIZED_PR || this == PING_PONG || this == STALE_PR ||
               this == TOO_MANY_FILES || this == SELF_MERGE || this == NO_REVIEWER ||
               this == HIGH_REWORK || this == REVIEWER_OVERLOAD || this == RUBBER_STAMP ||
               this == SINGLE_REVIEWER || this == QUICK_MERGE || this == NO_CROSS_TEAM_REVIEW ||
               this == UNRESOLVED_THREADS || this == SLOW_AUTHOR_RESPONSE;
    }

    public boolean isCommitBottleneck() {
        return this == HIGH_CHURN || this == LARGE_COMMITS || this == HOT_FILES ||
               this == POOR_COMMIT_MSG || this == FIXUP_COMMITS ||
               this == AFTER_HOURS || this == WEEKEND_WORK || this == CONTINUOUS_WORK ||
               this == KNOWLEDGE_ISLAND || this == LOW_OWNERSHIP || this == FORMER_CONTRIBUTOR;
    }
}
