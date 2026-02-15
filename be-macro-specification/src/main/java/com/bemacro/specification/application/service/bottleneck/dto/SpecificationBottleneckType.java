package com.bemacro.specification.application.service.bottleneck.dto;

/**
 * Types of bottlenecks that can be detected in specification analysis.
 * Title and description are resolved via i18n (MessageSource).
 * Message keys: spec.bottleneck.{name}.title and spec.bottleneck.{name}.description
 *
 * @author Ömer Karabaş
 */
public enum SpecificationBottleneckType {

    // ========== Flow Bottlenecks ==========
    /**
     * Item stuck in same state for too long (> zombieThresholdDays).
     * Default threshold: 14 days
     */
    ZOMBIE_ITEM,

    /**
     * Item with no activity for too long (> staleThresholdDays).
     * Default threshold: 7 days
     */
    STALE_ITEM,

    /**
     * Item moved backwards in workflow too many times (> pingPongThreshold).
     * Default threshold: 3 regressions
     */
    PING_PONG_ITEM,

    /**
     * Item with cycle time exceeding threshold (> longCycleTimeHours).
     * Default threshold: 168 hours (7 days)
     */
    LONG_CYCLE_TIME,

    // ========== WIP & Capacity Bottlenecks ==========
    /**
     * Too many items in progress at the same time.
     */
    HIGH_WIP,

    /**
     * High ratio of blocked items.
     */
    BLOCKED_RATIO,

    // ========== Quality Bottlenecks ==========
    /**
     * High defect rate in the backlog.
     */
    HIGH_DEFECT_RATE,

    /**
     * Items without assignee.
     */
    UNASSIGNED_ITEM;

    /**
     * Returns the message key for title.
     * Example: ZOMBIE_ITEM -> "spec.bottleneck.ZOMBIE_ITEM.title"
     */
    public String getTitleKey() {
        return "spec.bottleneck." + name() + ".title";
    }

    /**
     * Returns the message key for description.
     * Example: ZOMBIE_ITEM -> "spec.bottleneck.ZOMBIE_ITEM.description"
     */
    public String getDescriptionKey() {
        return "spec.bottleneck." + name() + ".description";
    }

    /**
     * Returns true if this bottleneck applies to individual items.
     */
    public boolean isItemBottleneck() {
        return this == ZOMBIE_ITEM || this == STALE_ITEM ||
                this == PING_PONG_ITEM || this == LONG_CYCLE_TIME ||
                this == UNASSIGNED_ITEM;
    }

    /**
     * Returns true if this bottleneck applies to the analysis as a whole.
     */
    public boolean isAnalysisBottleneck() {
        return this == HIGH_WIP || this == BLOCKED_RATIO || this == HIGH_DEFECT_RATE;
    }
}
