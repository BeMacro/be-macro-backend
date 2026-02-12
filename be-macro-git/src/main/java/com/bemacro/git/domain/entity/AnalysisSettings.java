package com.bemacro.git.domain.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * DevelopmentAnalysis için metrik ayarları (tüm alanlar null ise global'dan devralınır).
 * <p>
 * Work type sınıflandırması tek kriter: churnThresholdDays (örn. 21 gün).
 * 21 gün içinde değişen satır: kendi kodu → CHURN, başkasının kodu → HELP_OTHERS.
 * 21 gün dışında: yeni satır → NEW_WORK, mevcut satır değişikliği → REFACTOR.
 * Bkz. docs/WORK_TYPE_CLASSIFICATION.md
 */
@Embeddable
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisSettings {

    // ============ CORE THRESHOLD ============

    /**
     * Zaman penceresi (gün). Work type'ın tek sayısal kriteri.
     * İçinde: aynı yazar → Churn, farklı yazar → Help Others. Dışında: yeni satır → New Work, mevcut satır → Refactor.
     * Varsayılan: 21 (global ayarlardan).
     */
    @Column(name = "churn_threshold_days")
    private Integer churnThresholdDays;

    // ============ WORK TYPE MULTIPLIERS ============

    /**
     * New work multiplier for impact calculation.
     * Fresh code contribution weight.
     * Default: 1.0 (from global settings)
     */
    @Column(name = "new_work_multiplier")
    private Double newWorkMultiplier;

    /**
     * Refactor multiplier for impact calculation.
     * Code modified beyond churn threshold (legacy improvement).
     * Default: 0.8 (from global settings)
     */
    @Column(name = "refactor_multiplier")
    private Double refactorMultiplier;

    /**
     * Churn multiplier for impact calculation.
     * Code modified within threshold by same author (rework).
     * Lower value = less impact.
     * Default: 0.7 (from global settings)
     */
    @Column(name = "churn_multiplier")
    private Double churnMultiplier;

    /**
     * Help others multiplier for impact calculation.
     * Code modified within threshold by different author (collaboration).
     * Default: 1.1 (from global settings) - slightly higher as it shows teamwork
     */
    @Column(name = "help_others_multiplier")
    private Double helpOthersMultiplier;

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

    // ============ PR SIZE THRESHOLDS ============

    /**
     * Small PR threshold in lines.
     * PRs with fewer lines than this are "small".
     * Default: 50 lines (from global settings)
     */
    @Column(name = "small_pr_lines")
    private Integer smallPrLines;

    /**
     * Medium PR max threshold in lines.
     * PRs between small and this value are "medium".
     * Default: 200 lines (from global settings)
     */
    @Column(name = "medium_pr_max_lines")
    private Integer mediumPrMaxLines;

    /**
     * Large PR threshold in lines.
     * PRs with more lines than this are flagged as "large".
     * Default: 400 lines (from global settings)
     */
    @Column(name = "large_pr_lines")
    private Integer largePrLines;

    // ============ PR TIME TARGETS ============

    /**
     * First review target in hours.
     * Expected time for first review on PR.
     * Default: 4 hours (from global settings)
     */
    @Column(name = "first_review_target_hours")
    private Integer firstReviewTargetHours;

    /**
     * Merge time target in hours.
     * Expected time from PR open to merge.
     * Default: 24 hours (from global settings)
     */
    @Column(name = "merge_time_target_hours")
    private Integer mergeTimeTargetHours;

    // ============ PR FILTERS ============

    /**
     * Include draft PRs in analysis.
     * Default: false (from global settings)
     */
    @Column(name = "include_draft_prs")
    private Boolean includeDraftPrs;

    /**
     * Include closed (not merged) PRs in analysis.
     * Default: true (from global settings)
     */
    @Column(name = "include_closed_prs")
    private Boolean includeClosedPrs;

    // ============ ANALYSIS LIMITS (analiz başlarken set edilir) ============

    @Column(name = "max_commits_per_run")
    private Integer maxCommitsPerRun;

    @Column(name = "batch_size")
    private Integer batchSize;

    // ============ UTILITY METHODS ============

    /**
     * Checks if any setting is overridden (non-null).
     */
    public boolean hasOverrides() {
        return churnThresholdDays != null
                || newWorkMultiplier != null
                || refactorMultiplier != null
                || churnMultiplier != null
                || helpOthersMultiplier != null
                || additionMultiplier != null
                || deletionMultiplier != null
                || smallPrLines != null
                || mediumPrMaxLines != null
                || largePrLines != null
                || firstReviewTargetHours != null
                || mergeTimeTargetHours != null
                || includeDraftPrs != null
                || includeClosedPrs != null
                || maxCommitsPerRun != null
                || batchSize != null;
    }

    /**
     * Creates empty settings (all nulls - full inheritance).
     */
    public static AnalysisSettings empty() {
        return new AnalysisSettings();
    }

    /**
     * Creates default settings with standard values.
     */
    public static AnalysisSettings defaults() {
        return AnalysisSettings.builder()
                .churnThresholdDays(21)
                .newWorkMultiplier(1.0)
                .refactorMultiplier(0.8)
                .churnMultiplier(0.7)
                .helpOthersMultiplier(1.1)
                .additionMultiplier(1.0)
                .deletionMultiplier(0.5)
                .smallPrLines(50)
                .mediumPrMaxLines(200)
                .largePrLines(400)
                .firstReviewTargetHours(4)
                .mergeTimeTargetHours(24)
                .includeDraftPrs(false)
                .includeClosedPrs(true)
                .maxCommitsPerRun(5000)
                .batchSize(100)
                .build();
    }
}
