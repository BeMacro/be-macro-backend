package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Embeddable settings for metric calculation in DevelopmentAnalysis.
 * All fields are nullable - null values inherit from GlobalAnalysisSettings.
 *
 * @author Omer Karabas
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisSettings {

    // ============ THRESHOLDS ============

    /**
     * Legacy code threshold in days.
     * Code older than this is considered "legacy" when modified.
     * Default: 90 days (from global settings)
     */
    @Column(name = "legacy_threshold_days")
    private Integer legacyThresholdDays;

    /**
     * Churn threshold in days.
     * Lines modified by the same author within this period = churn.
     * Default: 21 days (from global settings)
     */
    @Column(name = "churn_threshold_days")
    private Integer churnThresholdDays;

    /**
     * Large PR threshold in lines.
     * PRs with more lines than this are flagged as "large".
     * Default: 400 lines (from global settings)
     */
    @Column(name = "large_pr_lines")
    private Integer largePrLines;

    /**
     * Review time target in hours.
     * Expected time for PR review.
     * Default: 24 hours (from global settings)
     */
    @Column(name = "review_time_target_hours")
    private Integer reviewTimeTargetHours;

    // ============ IMPACT/EFFORT MULTIPLIERS ============

    /**
     * Churn multiplier for impact calculation.
     * Lower value = less impact (it's rework).
     * Default: 0.7 (from global settings)
     */
    @Column(name = "churn_multiplier")
    private Double churnMultiplier;

    /**
     * New work multiplier for impact calculation.
     * Fresh code contribution weight.
     * Default: 1.0 (from global settings)
     */
    @Column(name = "new_work_multiplier")
    private Double newWorkMultiplier;

    /**
     * Refactor multiplier for impact calculation.
     * Legacy code improvement weight.
     * Default: 0.8 (from global settings)
     */
    @Column(name = "refactor_multiplier")
    private Double refactorMultiplier;

    // ============ LINE WEIGHT MULTIPLIERS ============

    /**
     * Addition multiplier.
     * Weight for added lines.
     * Default: 1.0 (from global settings)
     */
    @Column(name = "addition_multiplier")
    private Double additionMultiplier;

    /**
     * Deletion multiplier.
     * Weight for deleted lines (usually lower).
     * Default: 0.5 (from global settings)
     */
    @Column(name = "deletion_multiplier")
    private Double deletionMultiplier;

    // ============ UTILITY METHODS ============

    /**
     * Checks if any setting is overridden (non-null).
     */
    public boolean hasOverrides() {
        return legacyThresholdDays != null
                || churnThresholdDays != null
                || largePrLines != null
                || reviewTimeTargetHours != null
                || churnMultiplier != null
                || newWorkMultiplier != null
                || refactorMultiplier != null
                || additionMultiplier != null
                || deletionMultiplier != null;
    }

    /**
     * Creates empty settings (all nulls - full inheritance).
     */
    public static AnalysisSettings empty() {
        return new AnalysisSettings();
    }
}
